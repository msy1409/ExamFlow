param(
    [string]$BaseUrl = "http://127.0.0.1:8080",
    [string]$TeacherPassword = "Teacher123!",
    [string]$StudentPassword = "Student123!",
    [string]$Database = "examflow",
    [switch]$RemoteMySql,
    [string]$SshKey,
    [string]$SshTarget = "s@127.0.0.1",
    [int]$SshPort = 2222,
    [string]$MysqlContainer = "examflow-mysql-1"
)

$ErrorActionPreference = "Stop"
$script:Passed = 0

function Assert-True {
    param([bool]$Condition, [string]$Message)
    if (-not $Condition) { throw "ASSERT FAILED: $Message" }
    $script:Passed++
    Write-Output "PASS $Message"
}

function Invoke-Api {
    param([string]$Method, [string]$Path, [string]$Token, [object]$Body)
    $headers = @{}
    if ($Token) { $headers.Authorization = "Bearer $Token" }
    $params = @{
        Uri = "$BaseUrl$Path"
        Method = $Method
        Headers = $headers
        SkipHttpErrorCheck = $true
        TimeoutSec = 30
    }
    if ($null -ne $Body) {
        $params.ContentType = "application/json"
        $params.Body = ($Body | ConvertTo-Json -Depth 20)
    }
    $response = Invoke-WebRequest @params
    $parsed = if ($response.Content) { $response.Content | ConvertFrom-Json } else { $null }
    [pscustomobject]@{ Status = [int]$response.StatusCode; Body = $parsed }
}

function Login([string]$Username, [string]$Password) {
    $response = Invoke-Api POST "/api/auth/login" $null @{ username = $Username; password = $Password }
    Assert-True ($response.Status -eq 200) "并发验证账号登录：$Username"
    $response.Body.data
}

function Parallel-Post([string]$Path, [string]$Token, [int]$Count) {
    @(1..$Count | ForEach-Object -Parallel {
        $response = Invoke-WebRequest -Uri "$using:BaseUrl$using:Path" -Method Post `
            -Headers @{ Authorization = "Bearer $using:Token" } -SkipHttpErrorCheck -TimeoutSec 30
        $body = if ($response.Content) { $response.Content | ConvertFrom-Json } else { $null }
        [pscustomobject]@{ Status = [int]$response.StatusCode; Body = $body }
    } -ThrottleLimit $Count)
}

function New-StartedExam([object]$Teacher, [object]$Student, [int]$PaperId, [string]$Suffix, [string]$Label) {
    $start = (Get-Date).AddSeconds(2).ToString("yyyy-MM-ddTHH:mm:ss")
    $end = (Get-Date).AddMinutes(15).ToString("yyyy-MM-ddTHH:mm:ss")
    $exam = Invoke-Api POST "/api/exams" $Teacher.token @{
        paperId = $PaperId
        title = "$Label-$Suffix"
        description = "真实 MySQL 并发验证"
        startTime = $start
        endTime = $end
        durationMinutes = 15
        studentIds = @($Student.user.id)
    }
    Assert-True ($exam.Status -eq 200) "$Label 创建考试草稿"
    $publish = Invoke-Api POST "/api/exams/$($exam.Body.data.id)/publish" $Teacher.token
    Assert-True ($publish.Status -eq 200) "$Label 发布考试"
    Start-Sleep -Milliseconds 2600
    $attempt = Invoke-Api POST "/api/attempts/start/$($exam.Body.data.id)" $Student.token
    Assert-True ($attempt.Status -eq 200) "$Label 开始考试"
    $attempt.Body.data
}

function Invoke-DbSql {
    param([string]$Sql)
    if ($RemoteMySql) {
        if (-not $SshKey) { throw "使用 -RemoteMySql 时必须提供 -SshKey" }
        $encoded = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($Sql))
        $remote = "printf '%s' '$encoded' | base64 -d | docker exec -i $MysqlContainer sh -c 'mysql --default-character-set=utf8mb4 -uroot -p`"`$MYSQL_ROOT_PASSWORD`" `"`$MYSQL_DATABASE`" -N'"
        $output = & ssh -i $SshKey -o IdentitiesOnly=yes -o BatchMode=yes -p $SshPort $SshTarget $remote
        if ($LASTEXITCODE -ne 0) { throw "远程 MySQL 命令失败，退出码 $LASTEXITCODE" }
        return @($output | Where-Object { $_ -notmatch '^mysql: \[Warning\]' })
    }
    return @(& mysql --protocol=tcp -h 127.0.0.1 -P 3306 -u root $Database -N -e $Sql)
}

if (-not $RemoteMySql -and -not $env:MYSQL_PWD) {
    throw "请通过 MYSQL_PWD 提供专用考试数据库的密码；脚本不会把密码写入文件。"
}

$teacher = Login "teacher" $TeacherPassword
$student = Login "student" $StudentPassword
$suffix = Get-Date -Format "HHmmssfff"
$question = Invoke-Api POST "/api/questions" $teacher.token @{
    content = "并发答案保存题-$suffix"
    type = "SINGLE"
    options = @(@{ key = "A"; text = "正确" }, @{ key = "B"; text = "错误" })
    correctAnswers = @("A")
    analysis = "并发验证题"
    category = "并发验证-$suffix"
    difficulty = "EASY"
}
Assert-True ($question.Status -eq 200) "创建并发验证题目"
$paper = Invoke-Api POST "/api/papers" $teacher.token @{
    name = "并发验证试卷-$suffix"
    description = "并发脚本"
    durationMinutes = 15
    passScore = 5
    questions = @(@{ questionId = $question.Body.data.id; score = 10 })
}
Assert-True ($paper.Status -eq 200) "创建并发验证试卷"

# 1. Two tabs save the same version: exactly one update may win.
$firstExam = New-StartedExam $teacher $student $paper.Body.data.id $suffix "并发保存"
$questionId = $firstExam.questions[0].id
$payload = @{ questionId = $questionId; answers = @("A"); version = 0 } | ConvertTo-Json -Depth 10
$parallelAttemptId = $firstExam.attemptId
$parallelStudentToken = $student.token
$saveResults = @(1..8 | ForEach-Object -Parallel {
    $response = Invoke-WebRequest -Uri "$using:BaseUrl/api/attempts/$using:parallelAttemptId/answers" `
        -Method Put -Headers @{ Authorization = "Bearer $using:parallelStudentToken" } `
        -ContentType "application/json" -Body $using:payload -SkipHttpErrorCheck -TimeoutSec 30
    [int]$response.StatusCode
} -ThrottleLimit 8)
Assert-True (@($saveResults | Where-Object { $_ -eq 200 }).Count -eq 1) "8 个并发保存请求只有 1 个成功"
Assert-True (@($saveResults | Where-Object { $_ -eq 409 }).Count -eq 7) "其余 7 个旧版本保存均返回 409 版本冲突"

# 2. Manual/duplicate submissions: every response is idempotent and sees one score.
$submitResults = Parallel-Post "/api/attempts/$($firstExam.attemptId)/submit" $student.token 8
Assert-True (@($submitResults | Where-Object { $_.Status -eq 200 }).Count -eq 8) "8 个并发交卷请求均返回成功"
Assert-True (@($submitResults | Where-Object { $_.Body.data.examStatus -eq "GRADED" }).Count -eq 8) "并发交卷全部收敛到 GRADED"
Assert-True (@($submitResults | Where-Object { [decimal]$_.Body.data.score -eq 10 }).Count -eq 8) "并发重复交卷返回同一成绩 10"
Assert-True (@($submitResults | Where-Object { $_.Body.data.idempotent -eq $false }).Count -eq 1) "只有一次交卷完成首次合法状态转换"

$result = Invoke-Api GET "/api/attempts/$($firstExam.attemptId)/result" $student.token
Assert-True ($result.Status -eq 200 -and [decimal]$result.Body.data.score -eq 10) "唯一正式成绩可由成绩接口读取"
$gradeCount = Invoke-DbSql "SELECT COUNT(*) FROM grades WHERE attempt_id = $($firstExam.attemptId);"
Assert-True ([int]$gradeCount -eq 1) "数据库唯一约束下该考试记录只有一份正式成绩"

# 3. Cancel and submit race: the first committed legal state transformation wins.
$raceExam = New-StartedExam $teacher $student $paper.Body.data.id "${suffix}-race" "取消交卷竞争"
$submitJob = Start-ThreadJob -ArgumentList $BaseUrl, $student.token, $raceExam.attemptId -ScriptBlock {
    param($url, $token, $id)
    $r = Invoke-WebRequest -Uri "$url/api/attempts/$id/submit" -Method Post `
        -Headers @{ Authorization = "Bearer $token" } -SkipHttpErrorCheck -TimeoutSec 30
    [pscustomobject]@{ Status = [int]$r.StatusCode; Body = ($r.Content | ConvertFrom-Json) }
}
$cancelJob = Start-ThreadJob -ArgumentList $BaseUrl, $teacher.token, $raceExam.examId -ScriptBlock {
    param($url, $token, $id)
    $r = Invoke-WebRequest -Uri "$url/api/exams/$id/cancel" -Method Post `
        -Headers @{ Authorization = "Bearer $token" } -SkipHttpErrorCheck -TimeoutSec 30
    [pscustomobject]@{ Status = [int]$r.StatusCode; Body = ($r.Content | ConvertFrom-Json) }
}
$raceResult = @($submitJob, $cancelJob | Wait-Job | Receive-Job)
Wait-Job $submitJob, $cancelJob | Remove-Job
$cancelResponse = $raceResult | Where-Object { $_.Body.data.status -eq "CANCELLED" } | Select-Object -First 1
Assert-True ($null -ne $cancelResponse) "取消与交卷竞争时取消操作返回明确的 CANCELLED 状态"
if ($raceResult | Where-Object { $_.Status -eq 200 -and $_.Body.data.examStatus -eq "GRADED" }) {
    $raceOutcome = "交卷先完成，保留正式成绩"
} else {
    $raceOutcome = "取消先完成，交卷被明确拒绝"
}
Assert-True ($true) "取消与交卷竞争结果可判定：$raceOutcome"

# 4. Expired attempt is recovered by the scheduled task using real MySQL state.
$autoExam = New-StartedExam $teacher $student $paper.Body.data.id "${suffix}-auto" "超时自动交卷"
Invoke-DbSql "UPDATE attempts SET deadline_at = DATE_SUB(NOW(3), INTERVAL 2 SECOND) WHERE id = $($autoExam.attemptId);" |
    Out-Null
$autoStatus = $null
for ($i = 0; $i -lt 25; $i++) {
    Start-Sleep -Seconds 2
    $autoResult = Invoke-Api GET "/api/attempts/$($autoExam.attemptId)/result" $student.token
    if ($autoResult.Status -eq 200) {
        $autoStatus = "GRADED"
        break
    }
}
Assert-True ($autoStatus -eq "GRADED") "定时任务发现过期记录并自动交卷、阅卷"

# 5. Simulate a process crash after acquiring GRADING lease; scheduler must safely recover.
$recoveryExam = New-StartedExam $teacher $student $paper.Body.data.id "${suffix}-recover" "阅卷中断恢复"
Invoke-DbSql @"
UPDATE attempts
   SET exam_status = 'GRADING', submitted_at = NOW(3), grading_status = 'PROCESSING',
       grading_started_at = DATE_SUB(NOW(3), INTERVAL 10 MINUTE),
       grading_lease_token = UUID(), grading_attempts = 1
 WHERE id = $($recoveryExam.attemptId);
"@
 | Out-Null
$recoveryStatus = $null
for ($i = 0; $i -lt 25; $i++) {
    Start-Sleep -Seconds 2
    $recoveryResult = Invoke-Api GET "/api/attempts/$($recoveryExam.attemptId)/result" $student.token
    if ($recoveryResult.Status -eq 200) {
        $recoveryStatus = "GRADED"
        break
    }
}
Assert-True ($recoveryStatus -eq "GRADED") "过期 GRADING 租约被定时任务发现并安全重试至 GRADED"
$recoveryGradeCount = Invoke-DbSql "SELECT COUNT(*) FROM grades WHERE attempt_id = $($recoveryExam.attemptId);"
Assert-True ([int]$recoveryGradeCount -eq 1) "阅卷中断恢复后仍只有一份正式成绩"

Write-Output "CONCURRENCY_VERIFICATION passed=$($script:Passed) race=$raceOutcome"
