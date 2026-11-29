import { z } from "zod";

// CHANGE: admin form schemas mirror the backend PlanRequest/ScheduleRequest validation exactly
export const planFormSchema = z.object({
  name: z.string().min(2, "Plan name must be 2-120 characters").max(120),
  description: z.string().max(500, "Description must be at most 500 characters").optional(),
  sessionCount: z.coerce.number().int().min(1, "At least 1 session").max(200),
  validityDays: z.coerce.number().int().min(1, "At least 1 day").max(365),
  priceInr: z.coerce.number().min(100, "Price must be at least ₹100").max(200000, "Price must be at most ₹2,00,000"),
  badge: z.string().max(60).optional(),
  active: z.boolean(),
});

export type PlanFormValues = z.input<typeof planFormSchema>;

export const scheduleFormSchema = z.object({
  classType: z.string().min(2, "Class type must be 2-120 characters").max(120),
  trainerName: z.string().min(2, "Trainer name must be 2-120 characters").max(120),
  dayOfWeek: z.coerce.number().int().min(1, "Pick a day").max(7),
  startTime: z.string().regex(/^\d{2}:\d{2}$/, "Pick a start time"),
  durationMinutes: z.coerce.number().int().min(30, "At least 30 minutes").max(180),
  capacity: z.coerce.number().int().min(1, "At least 1").max(30),
  active: z.boolean(),
});

export type ScheduleFormValues = z.input<typeof scheduleFormSchema>;
