/* This file is generated from contracts/openapi.yaml. Do not edit manually. */

export interface AnswerDetail {
  questionId?: number
  content?: string
  type?: string
  options?: Array<OptionItem>
  correctAnswers?: Array<string>
  analysis?: string
  userAnswers?: Array<string>
  correct?: boolean
  score?: number
  maxScore?: number
}

export interface ApiResponseExamView {
  code?: number
  message?: string
  data?: ExamView
}

export interface ApiResponseGradeView {
  code?: number
  message?: string
  data?: GradeView
}

export interface ApiResponseImportResult {
  code?: number
  message?: string
  data?: ImportResult
}

export interface ApiResponseListMapStringObject {
  code?: number
  message?: string
  data?: Array<Record<string, unknown>>
}

export interface ApiResponseListStudentExamView {
  code?: number
  message?: string
  data?: Array<StudentExamView>
}

export interface ApiResponseLoginResponse {
  code?: number
  message?: string
  data?: LoginResponse
}

export interface ApiResponseMapStringObject {
  code?: number
  message?: string
  data?: Record<string, unknown>
}

export interface ApiResponsePageResultAttemptResultRow {
  code?: number
  message?: string
  data?: PageResultAttemptResultRow
}

export interface ApiResponsePageResultExamView {
  code?: number
  message?: string
  data?: PageResultExamView
}

export interface ApiResponsePageResultPaperView {
  code?: number
  message?: string
  data?: PageResultPaperView
}

export interface ApiResponsePageResultQuestionView {
  code?: number
  message?: string
  data?: PageResultQuestionView
}

export interface ApiResponsePageResultUserView {
  code?: number
  message?: string
  data?: PageResultUserView
}

export interface ApiResponsePageResultWrongQuestionView {
  code?: number
  message?: string
  data?: PageResultWrongQuestionView
}

export interface ApiResponsePaperView {
  code?: number
  message?: string
  data?: PaperView
}

export interface ApiResponseQuestionView {
  code?: number
  message?: string
  data?: QuestionView
}

export interface ApiResponseSavedAnswer {
  code?: number
  message?: string
  data?: SavedAnswer
}

export interface ApiResponseSubmissionView {
  code?: number
  message?: string
  data?: SubmissionView
}

export interface ApiResponseTakeExamView {
  code?: number
  message?: string
  data?: TakeExamView
}

export interface ApiResponseUserView {
  code?: number
  message?: string
  data?: UserView
}

export interface ApiResponseVoid {
  code?: number
  message?: string
  data?: unknown
}

export interface AttemptResultRow {
  attemptId?: number
  studentId?: number
  username?: string
  studentName?: string
  examStatus?: string
  startedAt?: string
  deadlineAt?: string
  submittedAt?: string
  score?: number
  passed?: boolean
}

export interface ChangePasswordRequest {
  oldPassword: string
  newPassword: string
}

export interface CreateUserRequest {
  username: string
  password: string
  realName: string
  email?: string
  role: string
}

export interface ExamRequest {
  paperId: number
  title: string
  description?: string
  startTime: string
  endTime: string
  durationMinutes?: number
  studentIds?: Array<number>
}

export interface ExamStats {
  assignedCount?: number
  startedCount?: number
  submittedCount?: number
  inProgressCount?: number
  averageScore?: number
  highestScore?: number
  lowestScore?: number
  passRate?: number
}

export interface ExamView {
  id?: number
  paperId?: number
  title?: string
  description?: string
  createdBy?: number
  startTime?: string
  endTime?: string
  durationMinutes?: number
  passScore?: number
  totalScore?: number
  status?: string
  studentIds?: Array<number>
  createdAt?: string
  publishedAt?: string
  cancelledAt?: string
  stats?: ExamStats
}

export interface GradeView {
  attemptId?: number
  examId?: number
  examTitle?: string
  studentId?: number
  studentName?: string
  score?: number
  passScore?: number
  totalScore?: number
  passed?: boolean
  examStatus?: string
  submittedAt?: string
  gradedAt?: string
  details?: Array<AnswerDetail>
  answersPublished?: boolean
}

export interface ImportError {
  row?: number
  message?: string
}

export interface ImportResult {
  total?: number
  success?: number
  failed?: number
  errors?: Array<ImportError>
}

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  token?: string
  user?: UserView
}

export interface OptionItem {
  key: string
  text: string
}

export interface PageResultAttemptResultRow {
  records?: Array<AttemptResultRow>
  total?: number
  page?: number
  size?: number
}

export interface PageResultExamView {
  records?: Array<ExamView>
  total?: number
  page?: number
  size?: number
}

export interface PageResultPaperView {
  records?: Array<PaperView>
  total?: number
  page?: number
  size?: number
}

export interface PageResultQuestionView {
  records?: Array<QuestionView>
  total?: number
  page?: number
  size?: number
}

export interface PageResultUserView {
  records?: Array<UserView>
  total?: number
  page?: number
  size?: number
}

export interface PageResultWrongQuestionView {
  records?: Array<WrongQuestionView>
  total?: number
  page?: number
  size?: number
}

export interface PaperQuestionInput {
  questionId: number
  score: number
}

export interface PaperQuestionView {
  questionId?: number
  score?: number
  sortOrder?: number
  question?: QuestionView
}

export interface PaperRequest {
  name: string
  description?: string
  durationMinutes: number
  passScore: number
  questions: Array<PaperQuestionInput>
}

export interface PaperView {
  id?: number
  name?: string
  description?: string
  createdBy?: number
  durationMinutes?: number
  passScore?: number
  totalScore?: number
  status?: string
  questions?: Array<PaperQuestionView>
  createdAt?: string
  updatedAt?: string
}

export interface QuestionRequest {
  content: string
  type: string
  options: Array<OptionItem>
  correctAnswers: Array<string>
  analysis?: string
  category: string
  difficulty: string
}

export interface QuestionView {
  id?: number
  content?: string
  type?: string
  options?: Array<OptionItem>
  correctAnswers?: Array<string>
  analysis?: string
  category?: string
  difficulty?: string
  createdBy?: number
  createdAt?: string
  updatedAt?: string
}

export interface RandomPaperRequest {
  name: string
  description?: string
  durationMinutes: number
  passScore: number
  rules: Array<RandomRule>
}

export interface RandomRule {
  category: string
  type: string
  difficulty: string
  count: number
  score: number
}

export interface RegisterRequest {
  username: string
  password: string
  realName: string
  email?: string
}

export interface SaveAnswerRequest {
  questionId: number
  answers?: Array<string>
  version: number
}

export interface SavedAnswer {
  questionId?: number
  answers?: Array<string>
  version?: number
  savedAt?: string
  deadlineAt?: string
}

export interface StudentExamView {
  id?: number
  title?: string
  description?: string
  startTime?: string
  endTime?: string
  durationMinutes?: number
  passScore?: number
  totalScore?: number
  status?: string
  attemptId?: number
  attemptStatus?: string
  deadlineAt?: string
  score?: number
  passed?: boolean
  canStart?: boolean
  serverNow?: string
}

export interface SubmissionView {
  attemptId?: number
  examStatus?: string
  score?: number
  passed?: boolean
  submittedAt?: string
  gradedAt?: string
  idempotent?: boolean
  message?: string
}

export interface TakeExamView {
  attemptId?: number
  examId?: number
  examTitle?: string
  description?: string
  startedAt?: string
  deadlineAt?: string
  examStatus?: string
  serverNow?: string
  totalScore?: number
  questions?: Array<TakeQuestion>
}

export interface TakeQuestion {
  id?: number
  content?: string
  type?: string
  options?: Array<OptionItem>
  score?: number
  sortOrder?: number
  answers?: Array<string>
  answerVersion?: number
}

export interface UpdateProfileRequest {
  realName: string
  email?: string
}

export interface UpdateUserRequest {
  role: string
  enabled: boolean
}

export interface UserView {
  id?: number
  username?: string
  realName?: string
  email?: string
  role?: string
  enabled?: boolean
  createdAt?: string
}

export interface WrongQuestionView {
  id?: number
  examId?: number
  examTitle?: string
  attemptId?: number
  content?: string
  type?: string
  options?: Array<OptionItem>
  correctAnswers?: Array<string>
  analysis?: string
  userAnswers?: Array<string>
  score?: number
  maxScore?: number
  createdAt?: string
}
