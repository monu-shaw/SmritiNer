import { z } from "zod";

export const pairingCodeSchema = z.string().trim().regex(/^[A-Za-z0-9]{6}$/).transform((code) => code.toUpperCase());
export const gameDomainSchema = z.enum(["MEMORY", "ATTENTION", "ROUTINE", "PATTERN", "FAMILY_FACE"]);
