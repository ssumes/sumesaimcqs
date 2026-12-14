import { ConnectorConfig, DataConnect, OperationOptions, ExecuteOperationResponse } from 'firebase-admin/data-connect';

export const connectorConfig: ConnectorConfig;

export type TimestampString = string;
export type UUIDString = string;
export type Int64String = string;
export type DateString = string;


export interface AdminCreateSubjectData {
  subject_insert: Subject_Key;
}

export interface AdminCreateSubjectVariables {
  name: string;
  description?: string | null;
  syllabusSummary?: string | null;
  difficulty: string;
  questionCount: number;
}

export interface AdminInsertQuestionData {
  question_insert: Question_Key;
}

export interface AdminInsertQuestionVariables {
  subjectId: UUIDString;
  questionNumber: number;
  prompt: string;
  optionA: string;
  optionB: string;
  optionC: string;
  optionD: string;
  correctOption: string;
  explanation?: string | null;
  difficulty: string;
}

export interface AttemptAnswer_Key {
  attemptId: UUIDString;
  questionId: UUIDString;
  __typename?: 'AttemptAnswer_Key';
}

export interface CompleteQuizAttemptData {
  quizAttempt_update?: QuizAttempt_Key | null;
}

export interface CompleteQuizAttemptVariables {
  attemptId: UUIDString;
  score: number;
}

export interface GetAttemptDetailsData {
  quizAttempt?: {
    id: UUIDString;
    score: number;
    totalQuestions: number;
    completed: boolean;
    startedAt: TimestampString;
    completedAt?: TimestampString | null;
    subject: {
      id: UUIDString;
      name: string;
    } & Subject_Key;
    attemptAnswers_on_attempt: ({
      selectedOption: string;
      isCorrect: boolean;
      question: {
        id: UUIDString;
        questionNumber: number;
        prompt: string;
        correctOption: string;
        explanation?: string | null;
      } & Question_Key;
    })[];
  } & QuizAttempt_Key;
}

export interface GetAttemptDetailsVariables {
  attemptId: UUIDString;
}

export interface GetMyProfileData {
  user?: {
    uid: string;
    email: string;
    displayName?: string | null;
    createdAt: TimestampString;
  } & User_Key;
}

export interface GetMyQuizAttemptsData {
  quizAttempts: ({
    id: UUIDString;
    score: number;
    totalQuestions: number;
    completed: boolean;
    startedAt: TimestampString;
    completedAt?: TimestampString | null;
    subject: {
      id: UUIDString;
      name: string;
      difficulty: string;
    } & Subject_Key;
  } & QuizAttempt_Key)[];
}

export interface GetQuestionsBySubjectData {
  questions: ({
    id: UUIDString;
    questionNumber: number;
    prompt: string;
    optionA: string;
    optionB: string;
    optionC: string;
    optionD: string;
    correctOption: string;
    explanation?: string | null;
    difficulty: string;
  } & Question_Key)[];
}

export interface GetQuestionsBySubjectVariables {
  subjectId: UUIDString;
}

export interface ListSubjectsData {
  subjects: ({
    id: UUIDString;
    name: string;
    description?: string | null;
    syllabusSummary?: string | null;
    difficulty: string;
    questionCount: number;
  } & Subject_Key)[];
}

export interface Question_Key {
  id: UUIDString;
  __typename?: 'Question_Key';
}

export interface QuizAttempt_Key {
  id: UUIDString;
  __typename?: 'QuizAttempt_Key';
}

export interface SaveAttemptAnswerData {
  attemptAnswer_upsert: AttemptAnswer_Key;
}

export interface SaveAttemptAnswerVariables {
  attemptId: UUIDString;
  questionId: UUIDString;
  selectedOption: string;
  isCorrect: boolean;
}

export interface StartQuizAttemptData {
  quizAttempt_insert: QuizAttempt_Key;
}

export interface StartQuizAttemptVariables {
  subjectId: UUIDString;
  totalQuestions: number;
}

export interface Subject_Key {
  id: UUIDString;
  __typename?: 'Subject_Key';
}

export interface UpsertUserProfileData {
  user_upsert: User_Key;
}

export interface UpsertUserProfileVariables {
  email: string;
  displayName?: string | null;
}

export interface User_Key {
  uid: string;
  __typename?: 'User_Key';
}

/** Generated Node Admin SDK operation action function for the 'UpsertUserProfile' Mutation. Allow users to execute without passing in DataConnect. */
export function upsertUserProfile(dc: DataConnect, vars: UpsertUserProfileVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<UpsertUserProfileData>>;
/** Generated Node Admin SDK operation action function for the 'UpsertUserProfile' Mutation. Allow users to pass in custom DataConnect instances. */
export function upsertUserProfile(vars: UpsertUserProfileVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<UpsertUserProfileData>>;

/** Generated Node Admin SDK operation action function for the 'StartQuizAttempt' Mutation. Allow users to execute without passing in DataConnect. */
export function startQuizAttempt(dc: DataConnect, vars: StartQuizAttemptVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<StartQuizAttemptData>>;
/** Generated Node Admin SDK operation action function for the 'StartQuizAttempt' Mutation. Allow users to pass in custom DataConnect instances. */
export function startQuizAttempt(vars: StartQuizAttemptVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<StartQuizAttemptData>>;

/** Generated Node Admin SDK operation action function for the 'SaveAttemptAnswer' Mutation. Allow users to execute without passing in DataConnect. */
export function saveAttemptAnswer(dc: DataConnect, vars: SaveAttemptAnswerVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<SaveAttemptAnswerData>>;
/** Generated Node Admin SDK operation action function for the 'SaveAttemptAnswer' Mutation. Allow users to pass in custom DataConnect instances. */
export function saveAttemptAnswer(vars: SaveAttemptAnswerVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<SaveAttemptAnswerData>>;

/** Generated Node Admin SDK operation action function for the 'CompleteQuizAttempt' Mutation. Allow users to execute without passing in DataConnect. */
export function completeQuizAttempt(dc: DataConnect, vars: CompleteQuizAttemptVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<CompleteQuizAttemptData>>;
/** Generated Node Admin SDK operation action function for the 'CompleteQuizAttempt' Mutation. Allow users to pass in custom DataConnect instances. */
export function completeQuizAttempt(vars: CompleteQuizAttemptVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<CompleteQuizAttemptData>>;

/** Generated Node Admin SDK operation action function for the 'AdminCreateSubject' Mutation. Allow users to execute without passing in DataConnect. */
export function adminCreateSubject(dc: DataConnect, vars: AdminCreateSubjectVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<AdminCreateSubjectData>>;
/** Generated Node Admin SDK operation action function for the 'AdminCreateSubject' Mutation. Allow users to pass in custom DataConnect instances. */
export function adminCreateSubject(vars: AdminCreateSubjectVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<AdminCreateSubjectData>>;

/** Generated Node Admin SDK operation action function for the 'AdminInsertQuestion' Mutation. Allow users to execute without passing in DataConnect. */
export function adminInsertQuestion(dc: DataConnect, vars: AdminInsertQuestionVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<AdminInsertQuestionData>>;
/** Generated Node Admin SDK operation action function for the 'AdminInsertQuestion' Mutation. Allow users to pass in custom DataConnect instances. */
export function adminInsertQuestion(vars: AdminInsertQuestionVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<AdminInsertQuestionData>>;

/** Generated Node Admin SDK operation action function for the 'ListSubjects' Query. Allow users to execute without passing in DataConnect. */
export function listSubjects(dc: DataConnect, options?: OperationOptions): Promise<ExecuteOperationResponse<ListSubjectsData>>;
/** Generated Node Admin SDK operation action function for the 'ListSubjects' Query. Allow users to pass in custom DataConnect instances. */
export function listSubjects(options?: OperationOptions): Promise<ExecuteOperationResponse<ListSubjectsData>>;

/** Generated Node Admin SDK operation action function for the 'GetQuestionsBySubject' Query. Allow users to execute without passing in DataConnect. */
export function getQuestionsBySubject(dc: DataConnect, vars: GetQuestionsBySubjectVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<GetQuestionsBySubjectData>>;
/** Generated Node Admin SDK operation action function for the 'GetQuestionsBySubject' Query. Allow users to pass in custom DataConnect instances. */
export function getQuestionsBySubject(vars: GetQuestionsBySubjectVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<GetQuestionsBySubjectData>>;

/** Generated Node Admin SDK operation action function for the 'GetMyProfile' Query. Allow users to execute without passing in DataConnect. */
export function getMyProfile(dc: DataConnect, options?: OperationOptions): Promise<ExecuteOperationResponse<GetMyProfileData>>;
/** Generated Node Admin SDK operation action function for the 'GetMyProfile' Query. Allow users to pass in custom DataConnect instances. */
export function getMyProfile(options?: OperationOptions): Promise<ExecuteOperationResponse<GetMyProfileData>>;

/** Generated Node Admin SDK operation action function for the 'GetMyQuizAttempts' Query. Allow users to execute without passing in DataConnect. */
export function getMyQuizAttempts(dc: DataConnect, options?: OperationOptions): Promise<ExecuteOperationResponse<GetMyQuizAttemptsData>>;
/** Generated Node Admin SDK operation action function for the 'GetMyQuizAttempts' Query. Allow users to pass in custom DataConnect instances. */
export function getMyQuizAttempts(options?: OperationOptions): Promise<ExecuteOperationResponse<GetMyQuizAttemptsData>>;

/** Generated Node Admin SDK operation action function for the 'GetAttemptDetails' Query. Allow users to execute without passing in DataConnect. */
export function getAttemptDetails(dc: DataConnect, vars: GetAttemptDetailsVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<GetAttemptDetailsData>>;
/** Generated Node Admin SDK operation action function for the 'GetAttemptDetails' Query. Allow users to pass in custom DataConnect instances. */
export function getAttemptDetails(vars: GetAttemptDetailsVariables, options?: OperationOptions): Promise<ExecuteOperationResponse<GetAttemptDetailsData>>;

