// Spring Boot REST API-ийн хариуны төрлүүд (api/src/main/java/mn/review/api/web/dto/Dtos.java-тай тохирно).
// Огноо JSON-д ISO мөр хэлбэрээр ирнэ.

export type Role = "USER" | "COMPANY_REP" | "ADMIN";
export type ContentStatus = "PUBLISHED" | "DISPUTED" | "INVALID" | "ARCHIVED";
export type EmploymentStatus = "CURRENT" | "FORMER";
export type ContractType = "PERMANENT" | "FIXED_TERM" | "PROBATION" | "INTERNSHIP";
export type InterviewResult = "OFFER" | "REJECTED" | "NO_RESPONSE";
export type RequestStatus = "PENDING" | "APPROVED" | "REJECTED";
export type AuthDocType = "ID_CARD" | "POWER_OF_ATTORNEY";

export interface Company {
  id: string;
  slug: string;
  name: string;
  registerNumber: string | null;
  industry: string;
  location: string;
  size: string | null;
  description: string | null;
  logoUrl: string | null;
  website: string | null;
  isActive: boolean;
  isVerified: boolean;
  overallScore: number | null;
  reviewCount: number;
  createdAt: string;
}

export interface Criterion {
  id: string;
  code: string;
  key: string;
  name: string;
  sortOrder: number;
  weight: number;
  pairwise: number[] | null;
}

export interface Review {
  id: string;
  jobTitle: string;
  employmentStatus: EmploymentStatus;
  pros: string;
  cons: string;
  isAnonymous: boolean;
  authorName: string | null;
  status: ContentStatus;
  flagReason: string | null;
  createdAt: string;
  ratings: { stars: number; criterion: { code: string; key: string; name: string; sortOrder: number } }[];
  response: { body: string; createdAt: string } | null;
}

export interface Salary {
  id: string;
  jobCategory: string;
  monthlySalary: number;
  experience: string;
  contractType: ContractType;
  contractMonths: number | null;
  probationMonths: number | null;
  hasPenaltyClause: boolean;
  extraDuties: string | null;
  status: ContentStatus;
  flagReason: string | null;
  createdAt: string;
}

export interface Interview {
  id: string;
  position: string;
  stages: string;
  questions: string;
  difficulty: number;
  result: InterviewResult;
  isAnonymous: boolean;
  authorName: string | null;
  status: ContentStatus;
  flagReason: string | null;
  createdAt: string;
}

export interface User {
  id: string;
  phoneLast4: string | null;
  displayName: string | null;
  role: Role;
  companyId: string | null;
  companySlug: string | null;
  companyName: string | null;
  isBlocked: boolean;
  createdAt: string;
}

export interface Breakdown {
  reviewCount: number;
  visible: boolean;
  stars: number | null;
  criteria: { code: string; key: string; name: string; weight: number; average: number | null }[];
}

export interface SalaryStat {
  category: string;
  count: number;
  visible: boolean;
  min: number | null;
  median: number | null;
  max: number | null;
}

export interface ContractSummary {
  n: number;
  penalty: number;
  probation: number;
  probationAvg: number | null;
  extra: number;
  permanent: number;
}

export interface Page<T> {
  total: number;
  page: number;
  size: number;
  items: T[];
}

export interface CompanyDetail {
  company: Company;
  breakdown: Breakdown;
  salaryCount: number;
  interviewCount: number;
  contract: ContractSummary | null;
  latestReviews: Review[];
}

export interface CompanyRequest {
  id: string;
  companyName: string;
  registerNumber: string;
  industry: string;
  location: string;
  website: string | null;
  officialEmail: string;
  registryIssuedAt: string;
  authDocType: AuthDocType;
  registryDocPath: string | null;
  authDocPath: string | null;
  status: RequestStatus;
  rejectReason: string | null;
  createdAt: string;
  decidedAt: string | null;
  existingCompanyName: string | null;
  existingCompanySlug: string | null;
}

export interface MyRequest {
  id: string;
  companyName: string;
  registerNumber: string;
  status: RequestStatus;
  rejectReason: string | null;
  emailVerified: boolean;
  createdAt: string;
  decidedAt: string | null;
  companySlug: string | null;
}

export type Owned<T> = { company: { name: string; slug: string }; entry: T };
export type Disputed<T> = { companyName: string; companySlug: string; entry: T };
