import { z } from "zod";

const httpsUrl = z.string().url().refine((value) => {
  try { return new URL(value).protocol === "https:"; } catch { return false; }
}, "source_url must be HTTPS");

export const draftSchema = z.object({
  title: z.string().trim().min(1).max(500),
  category: z.string().trim().min(1).max(120),
  issuer: z.string().trim().min(1).max(300),
  documentNumber: z.string().trim().max(120).default(""),
  approvalDate: z.string().max(40).default(""),
  publicationDate: z.string().max(40).default(""),
  effectiveDate: z.string().max(40).default(""),
  sourceName: z.string().trim().min(1).max(300),
  sourceUrl: httpsUrl,
  bodyText: z.string().trim().min(1).max(2_000_000),
  changeSummary: z.string().trim().max(4000).default("Initial draft")
});

export const versionSchema = z.object({
  sourceName: z.string().trim().min(1).max(300),
  sourceUrl: httpsUrl,
  bodyText: z.string().trim().min(1).max(2_000_000),
  changeSummary: z.string().trim().min(1).max(4000)
});

export const reviewSchema = z.object({
  decision: z.enum(["APPROVED", "REJECTED"]),
  reason: z.string().trim().min(5).max(4000)
});

export const publishSchema = z.object({
  legalStatus: z.enum(["VERIFIED", "AMENDED", "REPEALED"]),
  effectiveFrom: z.string().max(40).default("")
});
