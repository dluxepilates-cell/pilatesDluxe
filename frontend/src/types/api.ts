// CHANGE: shared API types mirror the backend DTOs exactly (single source of truth: Spring records)
export type Role = "USER" | "ADMIN";

export interface User {
  id: number;
  name: string;
  email: string;
  phone: string | null;
  role: Role;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: User;
}

export interface Plan {
  id: number;
  name: string;
  description: string | null;
  sessionCount: number;
  validityDays: number;
  priceInr: number;
  badge: string | null;
  active: boolean;
}

export interface Schedule {
  id: number;
  classType: string;
  trainerName: string;
  dayOfWeek: number; // ISO: 1=Mon .. 7=Sun
  startTime: string; // "07:00"
  endTime: string;
  durationMinutes: number;
  capacity: number;
  bookedCount: number;
  seatsLeft: number;
  active: boolean;
}

export interface Credit {
  id: number;
  planId: number;
  planName: string;
  totalSessions: number;
  remainingSessions: number;
  pricePaid: number;
  status: "ACTIVE" | "EXHAUSTED" | "EXPIRED";
  purchasedAt: string;
  expiresAt: string;
}

export interface ScheduleSummary {
  id: number;
  classType: string;
  trainerName: string;
  dayOfWeek: number;
  startTime: string;
  endTime: string;
  durationMinutes: number;
}

export interface Booking {
  id: number;
  schedule: ScheduleSummary;
  bookingDate: string;
  status: "BOOKED" | "CANCELLED";
  creditId: number | null;
}

export interface DashboardStats {
  sessionsUsed: number;
  sessionsRemaining: number;
  upcomingCount: number;
}

export interface Dashboard {
  credits: Credit[];
  upcomingBookings: Booking[];
  history: Booking[];
  stats: DashboardStats;
}

// CHANGE: admin member roster types (staff console for customer info + bookings)
export type MemberStatus = "ACTIVE" | "EXPIRING_SOON" | "NO_CREDITS";

export interface AdminMember {
  id: number;
  name: string;
  email: string;
  phone: string | null;
  joinedAt: string;
  planName: string | null;
  remainingSessions: number;
  activeCredits: number;
  expiresAt: string | null;
  status: MemberStatus;
  upcomingCount: number;
}

export interface AdminMemberDetail {
  id: number;
  name: string;
  email: string;
  phone: string | null;
  joinedAt: string;
  credits: Credit[];
  upcomingBookings: Booking[];
  history: Booking[];
}

// CHANGE: consistent error envelope from the backend's GlobalExceptionHandler
export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path?: string;
  fieldErrors?: Record<string, string>;
}
