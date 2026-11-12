import { execFileSync } from "node:child_process"
import path from "node:path"
import { readRootEnv } from "./rootEnv"

function psql(sql: string): string {
  const db = readRootEnv("POSTGRES_DB") ?? "unipass"
  const user = readRootEnv("POSTGRES_USER") ?? "unipass"
  const repo = path.resolve(__dirname, "../../..")
  return execFileSync(
    "docker",
    ["exec", "-i", "unipass-postgres-1", "psql", "-U", user, "-d", db, "-tAc", sql],
    { cwd: repo, encoding: "utf8" },
  ).trim()
}

/** Needed when SEED_ENTITLEMENT_CATALOG=false — tap ALIGHT calls FraudTravelAlertService. */
export function ensureImpossibleTravelFraudModel() {
  psql(`
    INSERT INTO tblaimodelregistry
      (modelid, modelcode, modelversion, modelpurpose, algorithm, status, activatedat, createdby, updatedby)
    SELECT 2, 'IMPOSSIBLE_TRAVEL_RULE', '1.0.0', 'FRAUD', 'RULE', 'ACTIVE', NOW(),
           '00000000-0000-7000-8000-000000000001'::uuid,
           '00000000-0000-7000-8000-000000000001'::uuid
    WHERE NOT EXISTS (
      SELECT 1 FROM tblaimodelregistry WHERE modelcode = 'IMPOSSIBLE_TRAVEL_RULE'
    );
  `)
}

/**
 * Local e2e fixture: ensure + credit tblaccountbalance when direct top-up / ZaloPay is off.
 * openAccount does not create the balance row until first ledger post — insert if missing.
 */
export function creditWalletByEmail(email: string, amountVnd: number) {
  const safeEmail = email.replace(/'/g, "''")
  const accountId = psql(`
    SELECT ta.transitaccountid::text
    FROM tbltransitaccount ta
    JOIN tblpassenger p ON p.passengerid = ta.passengerid
    WHERE lower(p.email) = lower('${safeEmail}')
      AND ta.status <> 'CLOSED'
    ORDER BY ta.openedat DESC
    LIMIT 1;
  `)
  if (!accountId) {
    throw new Error(`creditWalletByEmail: no transit account for ${email} — open /tickets once first`)
  }
  psql(`
    INSERT INTO tblaccountbalance (transitaccountid, balancevnd, overdraftlimitvnd, updatedat, rowversion)
    VALUES ('${accountId}'::uuid, 0, 0, NOW(), 1)
    ON CONFLICT (transitaccountid) DO NOTHING;
  `)
  const out = psql(`
    UPDATE tblaccountbalance
    SET balancevnd = balancevnd + ${Number(amountVnd)},
        updatedat = NOW(),
        rowversion = rowversion + 1
    WHERE transitaccountid = '${accountId}'::uuid
    RETURNING balancevnd;
  `)
  if (!out) {
    throw new Error(`creditWalletByEmail: update failed for ${email} / ${accountId}`)
  }
  return Number(out)
}
