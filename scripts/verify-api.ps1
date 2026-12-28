param(
    [string]$BaseUrl = "http://127.0.0.1:8080",
    [string]$TeacherPassword = "Teacher123!",
    [string]$StudentPassword = "Student123!",
    [string]$AdminPassword = "Admin123!"
)

$ErrorActionPreference = "Stop"
$script:Passed = 0
$script:Failed = 0

function Assert-True {
    param([bool]$Condition, [string]$Message)
    if (-not $Condition) {
        $script:Failed++
        throw "ASSERT FAILED: $Message"
    }
    $script:Passed++
    Write-Output "PASS $Message"
}

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        [string]$Token,
        [object]$Body
    )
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
    $parsed = $null
    if ($response.Content) {
        try { $parsed = $response.Content | ConvertFrom-Json } catch { $parsed = $response.Content }
    }
    return [pscustomobject]@{ Status = [int]$response.StatusCode; Body = $parsed }
}

function Login {
    param([string]$Username, [string]$Password)
    $response = Invoke-Api POST "/api/auth/login" $null @{ username = $Username; password = $Password }
    Assert-True ($response.Status -eq 200 -and $response.Body.code -eq 0) "登录账号 $Username"
    return $response.Body.data
}

$teacher = Login "teacher" $TeacherPassword
$student = Login "student" $StudentPassword
$admin = Login "admin" $AdminPassword
$teacherToken = $teacher.token
$studentToken = $student.token
$adminToken = $admin.token
$studentId = $student.user.id

$suffix = Get-Date -Format "HHmmssfff"
$single = Invoke-Api POST "/api/questions" $teacherToken @{
    content = "HTTP 默认端口是？[$suffix]"
    type = "SINGLE"
    options = @(
        @{ key = "A"; text = "80" },
        @{ key = "B"; text = "443" },
        @{ key = "C"; text = "22" },
        @{ key = "D"; text = "3306" }
    )
    correctAnswers = @("A")
    analysis = "HTTP 默认使用 80 端口。"
    category = "计算机网络-$suffix"
    difficulty = "EASY"
}
Assert-True ($single.Status -eq 200) "教师创建单选题"

$multiple = Invoke-Api POST "/api/questions" $teacherToken @{
    content = "以下哪些属于传输层协议？[$suffix]"
    type = "MULTIPLE"
    options = @(
        @{ key = "A"; text = "TCP" },
        @{ key = "B"; text = "UDP" },
        @{ key = "C"; text = "HTTP" },
        @{ key = "D"; text = "IP" }
    )
    correctAnswers = @("A", "B")
    analysis = "TCP 与 UDP 属于传输层协议。"
    category = "计算机网络-$suffix"
    difficulty = "MEDIUM"
}
Assert-True ($multiple.Status -eq 200) "教师创建多选题"

$paper = Invoke-Api POST "/api/papers" $teacherToken @{
    name = "ExamFlow 联调试卷-$suffix"
    description = "由真实 MySQL 联调脚本创建"
    durationMinutes = 30
    passScore = 6
    questions = @(
        @{ questionId = $single.Body.data.id; score = 10 },
        @{ questionId = $multiple.Body.data.id; score = 10 }
    )
}
Assert-True ($paper.Status -eq 200 -and [decimal]$paper.Body.data.totalScore -eq 20) "手动组卷并计算总分"

$randomPaper = Invoke-Api POST "/api/papers/random" $teacherToken @{
    name = "ExamFlow 随机组卷-$suffix"
    description = "真实数据库随机抽题"
    durationMinutes = 20
    passScore = 5
    rules = @(
        @{
            category = "计算机网络-$suffix"
            type = "SINGLE"
            difficulty = "EASY"
            count = 1
            score = 7
        }
    )
}
Assert-True ($randomPaper.Status -eq 200 -and [decimal]$randomPaper.Body.data.totalScore -eq 7) "随机组卷按规则固定抽题和分值"

$missingRandomPaper = Invoke-Api POST "/api/papers/random" $teacherToken @{
    name = "ExamFlow 缺题失败-$suffix"
    description = "规则题量不足时必须整体失败"
    durationMinutes = 20
    passScore = 5
    rules = @(
        @{
            category = "计算机网络-$suffix"
            type = "SINGLE"
            difficulty = "EASY"
            count = 2
            score = 7
        }
    )
}
Assert-True (
    $missingRandomPaper.Status -eq 409 -and
    $missingRandomPaper.Body.message -match "缺少 1 题"
) "随机组卷题量不足时整体失败并返回缺少数量"

$start = (Get-Date).AddSeconds(3).ToString("yyyy-MM-ddTHH:mm:ss")
$end = (Get-Date).AddMinutes(15).ToString("yyyy-MM-ddTHH:mm:ss")
$exam = Invoke-Api POST "/api/exams" $teacherToken @{
    paperId = $paper.Body.data.id
    title = "ExamFlow 闭环考试-$suffix"
    description = "服务端计时、自动保存与幂等交卷验证"
    startTime = $start
    endTime = $end
    durationMinutes = 30
    studentIds = @($studentId)
}
Assert-True ($exam.Status -eq 200 -and $exam.Body.data.status -eq "DRAFT") "教师创建考试草稿"

$examId = $exam.Body.data.id
$published = Invoke-Api POST "/api/exams/$examId/publish" $teacherToken
Assert-True ($published.Status -eq 200 -and $published.Body.data.status -eq "PUBLISHED") "发布考试并原子创建题目快照"

Start-Sleep -Seconds 4
$started = Invoke-Api POST "/api/attempts/start/$examId" $studentToken
Assert-True ($started.Status -eq 200 -and $started.Body.data.examStatus -eq "IN_PROGRESS") "学生开始考试并由服务端创建截止时间"
$attemptId = $started.Body.data.attemptId
$questions = $started.Body.data.questions
$q1 = $questions | Where-Object { $_.type -eq "SINGLE" }
$q2 = $questions | Where-Object { $_.type -eq "MULTIPLE" }

$saveOne = Invoke-Api PUT "/api/attempts/$attemptId/answers" $studentToken @{
    questionId = $q1.id
    answers = @("A")
    version = 0
}
Assert-True ($saveOne.Status -eq 200 -and $saveOne.Body.data.version -eq 1) "首次保存单选题答案，版本从 0 变为 1"

$stale = Invoke-Api PUT "/api/attempts/$attemptId/answers" $studentToken @{
    questionId = $q1.id
    answers = @("B")
    version = 0
}
Assert-True ($stale.Status -eq 409 -and $stale.Body.code -eq 40901 -and $stale.Body.data.latestVersion -eq 1) "旧版本保存被拒绝并返回最新答案"

$illegal = Invoke-Api PUT "/api/attempts/$attemptId/answers" $studentToken @{
    questionId = $q1.id
    answers = @("Z")
    version = 1
}
Assert-True ($illegal.Status -eq 400) "非法选项 ID 被拒绝"

$saveTwo = Invoke-Api PUT "/api/attempts/$attemptId/answers" $studentToken @{
    questionId = $q2.id
    answers = @("A")
    version = 0
}
Assert-True ($saveTwo.Status -eq 200 -and $saveTwo.Body.data.version -eq 1) "保存少选的多选题答案"

$resumed = Invoke-Api GET "/api/attempts/$attemptId" $studentToken
$resumedQ1 = $resumed.Body.data.questions | Where-Object { $_.id -eq $q1.id }
Assert-True ($resumed.Status -eq 200 -and $resumedQ1.answerVersion -eq 1 -and $resumedQ1.answers[0] -eq "A") "刷新恢复服务端答案和版本"

$submitted = Invoke-Api POST "/api/attempts/$attemptId/submit" $studentToken
Assert-True ($submitted.Status -eq 200 -and $submitted.Body.data.examStatus -eq "GRADED") "手动交卷并完成自动阅卷"
Assert-True ([decimal]$submitted.Body.data.score -eq 10) "多选题少选得 0 分，总分正确"

$repeat = Invoke-Api POST "/api/attempts/$attemptId/submit" $studentToken
Assert-True ($repeat.Status -eq 200 -and $repeat.Body.data.idempotent -eq $true -and [decimal]$repeat.Body.data.score -eq 10) "重复交卷幂等返回同一成绩"

$result = Invoke-Api GET "/api/attempts/$attemptId/result" $studentToken
Assert-True ($result.Status -eq 200 -and $result.Body.data.details.Count -eq 2) "学生查看逐题成绩与快照详情"
Assert-True (($result.Body.data.details | Where-Object { $_.correct -eq $false }).Count -eq 1) "至少一道错题生成逐题明细"

$wrong = Invoke-Api GET "/api/wrong-questions" $studentToken
Assert-True ($wrong.Status -eq 200 -and $wrong.Body.data.total -ge 1) "错题本生成与该次考试快照关联的错题"

$teacherResults = Invoke-Api GET "/api/exams/$examId/results" $teacherToken
Assert-True ($teacherResults.Status -eq 200 -and $teacherResults.Body.data.total -ge 1) "教师查看真实参与与成绩记录"

$dashboard = Invoke-Api GET "/api/dashboard" $teacherToken
Assert-True ($dashboard.Status -eq 200) "教师仪表盘读取真实数据库统计"

$unauthorized = Invoke-Api GET "/api/questions" $null
Assert-True ($unauthorized.Status -eq 401) "未认证访问受保护接口返回 401"

$otherName = "other_$suffix"
$registered = Invoke-Api POST "/api/auth/register" $null @{
    username = $otherName
    password = "OtherStudent123!"
    realName = "越权验证学生"
    email = "$otherName@examflow.local"
}
Assert-True ($registered.Status -eq 200 -and $registered.Body.data.role -eq "STUDENT") "公开注册只能创建学生角色"
$other = Login $otherName "OtherStudent123!"
$idor = Invoke-Api GET "/api/attempts/$attemptId/result" $other.token
Assert-True ($idor.Status -eq 403) "学生修改记录 ID 无法读取其他学生成绩"

$adminList = Invoke-Api GET "/api/admin/users?page=1&size=10" $adminToken
Assert-True ($adminList.Status -eq 200) "管理员分页查看用户"

$managedName = "managed_$suffix"
$createdUser = Invoke-Api POST "/api/admin/users" $adminToken @{
    username = $managedName
    password = "ManagedPass123!"
    realName = "管理员创建用户"
    role = "STUDENT"
}
Assert-True ($createdUser.Status -eq 200 -and $createdUser.Body.data.enabled -eq $true) "管理员创建可登录用户"
$managedId = $createdUser.Body.data.id
$managedLogin = Login $managedName "ManagedPass123!"
Assert-True ($managedLogin.user.role -eq "STUDENT") "管理员创建的用户可以真实登录"

$disabled = Invoke-Api PUT "/api/admin/users/$managedId" $adminToken @{
    role = "STUDENT"
    enabled = $false
}
Assert-True ($disabled.Status -eq 200 -and $disabled.Body.data.enabled -eq $false) "管理员停用账号"
$disabledLogin = Invoke-Api POST "/api/auth/login" $null @{
    username = $managedName
    password = "ManagedPass123!"
}
Assert-True ($disabledLogin.Status -eq 401) "停用账号不能继续登录"

$enabled = Invoke-Api PUT "/api/admin/users/$managedId" $adminToken @{
    role = "STUDENT"
    enabled = $true
}
Assert-True ($enabled.Status -eq 200 -and $enabled.Body.data.enabled -eq $true) "管理员重新启用账号"
$enabledLogin = Login $managedName "ManagedPass123!"
Assert-True ($enabledLogin.user.enabled -eq $true) "重新启用后账号恢复登录"

$selfDisable = Invoke-Api PUT "/api/admin/users/$($admin.user.id)" $adminToken @{
    role = "ADMIN"
    enabled = $false
}
Assert-True ($selfDisable.Status -eq 400) "管理员不能停用自己"

$studentAdminAccess = Invoke-Api GET "/api/admin/users?page=1&size=10" $studentToken
Assert-True ($studentAdminAccess.Status -eq 403) "学生不能访问管理员用户接口"

Write-Output "API_VERIFICATION passed=$($script:Passed) failed=$($script:Failed) examId=$examId attemptId=$attemptId"
