import test from "node:test";
import assert from "node:assert/strict";
import { draftSchema, versionSchema, reviewSchema, publishSchema } from "../src/validation.js";

const validDraft = {
  title: "قانون نمونه",
  category: "قوانین",
  issuer: "مرجع صادرکننده",
  sourceName: "روزنامه رسمی",
  sourceUrl: "https://rrk.ir/document",
  bodyText: "متن سند",
  changeSummary: "نسخه اولیه"
};

test("accepts complete draft with HTTPS source", () => {
  assert.equal(draftSchema.safeParse(validDraft).success, true);
});

test("rejects non-HTTPS source", () => {
  assert.equal(draftSchema.safeParse({...validDraft, sourceUrl:"http://example.com"}).success, false);
});

test("rejects empty legal text", () => {
  assert.equal(draftSchema.safeParse({...validDraft, bodyText:"   "}).success, false);
});

test("review decisions are restricted and require a reason", () => {
  assert.equal(reviewSchema.safeParse({decision:"APPROVED",reason:"منبع و متن کنترل شد"}).success, true);
  assert.equal(reviewSchema.safeParse({decision:"PUBLISHED",reason:"ok"}).success, false);
  assert.equal(reviewSchema.safeParse({decision:"REJECTED",reason:""}).success, false);
});

test("publication status is restricted to legal statuses", () => {
  assert.equal(publishSchema.safeParse({legalStatus:"VERIFIED"}).success, true);
  assert.equal(publishSchema.safeParse({legalStatus:"DRAFT"}).success, false);
});

test("version drafts require only version content and source metadata", () => {
  const version = {
    sourceName: "روزنامه رسمی",
    sourceUrl: "https://rrk.ir/document",
    bodyText: "متن اصلاحیه",
    changeSummary: "اصلاح ماده ۵"
  };
  assert.equal(versionSchema.safeParse(version).success, true);
  assert.equal(versionSchema.safeParse({...version, sourceUrl:"http://rrk.ir/document"}).success, false);
  assert.equal(versionSchema.safeParse({...version, bodyText:" "}).success, false);
  assert.equal(versionSchema.safeParse({...version, changeSummary:""}).success, false);
});
