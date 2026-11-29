import { z } from "zod";

// CHANGE: Zod schemas drive React Hook Form validation - mirrors the backend Bean Validation rules
export const registerSchema = z.object({
  name: z.string().min(2, "Name must be 2-100 characters").max(100),
  email: z.string().email("Enter a valid email address").max(150),
  phone: z
    .string()
    .optional()
    .refine((v) => !v || /^(\+91)?[6-9]\d{9}$/.test(v), "Enter a valid 10-digit Indian mobile number"),
  password: z
    .string()
    .min(8, "Password must be at least 8 characters")
    .max(72)
    .regex(/(?=.*[A-Za-z])/, "Password must contain a letter")
    .regex(/(?=.*\d)/, "Password must contain a number"),
});

export type RegisterFormValues = z.infer<typeof registerSchema>;

export const loginSchema = z.object({
  email: z.string().email("Enter a valid email address"),
  password: z.string().min(1, "Password is required"),
});

export type LoginFormValues = z.infer<typeof loginSchema>;
