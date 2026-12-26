export interface GooglePurchase {
  purchaseState?: number;
  consumptionState?: number;
  orderId?: string;
}

export interface SettlementSteps<Wallet> {
  lookup: () => Promise<GooglePurchase>;
  credit: (purchase: GooglePurchase) => Promise<{ status: string; wallet: Wallet }>;
  consume: () => Promise<void>;
}

export type Settlement<Wallet> =
  | { completed: false; purchaseState: number | null }
  | { completed: true; status: string; wallet: Wallet; consumed: boolean };

/**
 * Credits first and consumes second. Crediting is idempotent by purchase token, so a failed consume leaves a
 * purchase that the app reports again and that costs the buyer nothing. In the opposite order a failed credit
 * would take the money and give no crystals.
 */
export async function settlePurchase<Wallet>(steps: SettlementSteps<Wallet>): Promise<Settlement<Wallet>> {
  const purchase = await steps.lookup();
  // purchaseState: 0 = purchased, 1 = cancelled, 2 = pending
  if (purchase.purchaseState !== 0) {
    return { completed: false, purchaseState: purchase.purchaseState ?? null };
  }

  const { status, wallet } = await steps.credit(purchase);
  if (purchase.consumptionState === 1) return { completed: true, status, wallet, consumed: true };

  try {
    await steps.consume();
    return { completed: true, status, wallet, consumed: true };
  } catch (error) {
    console.error("verify-play-purchase: credited, but consume failed; the app will report the purchase again", error);
    return { completed: true, status, wallet, consumed: false };
  }
}
