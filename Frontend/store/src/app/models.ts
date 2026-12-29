export interface StoreItem {
  id?: number;
  name: string;
  description: string;
  type: string;
  price: number;
  available: boolean;
  /** Adresse de la photo, null tant qu'il n'y en a pas. Calculée par le service. */
  imageUrl?: string | null;
  /** Jeu du catalogue NexusPlay auquel l'objet est lié. */
  gameId?: number | null;
  /** Visuel du catalogue des jeux, utilisé tant qu'aucune photo n'est envoyée. */
  artworkUrl?: string | null;
}

export interface Game { id: number; name: string; backgroundUrl: string | null }

export interface InventoryItem {
  id: number;
  playerId: string;
  storeItem: StoreItem;
  pricePaid: number;
  purchaseDate: string;
  equipped: boolean;
}

export interface Wallet {
  id: number;
  playerId: string;
  balance: number;
}

export interface Transaction {
  id: number;
  playerId: string;
  type: string;
  itemName: string;
  amount: number;
  occurredAt: string;
}

export interface Player {
  id: string;
  displayName: string;
  username: string;
}

export const TYPES: Record<string, { label: string }> = {
  SKIN: { label: 'Skin' },
  BADGE: { label: 'Badge' },
  EMOTE: { label: 'Emote' },
  AVATAR_FRAME: { label: "Cadre d'avatar" },
};

/** sign : +1 crédit, -1 débit, 0 pour information (le solde ne change pas). */
export const TRANSACTIONS: Record<string, { label: string; sign: number }> = {
  WELCOME: { label: 'Bienvenue', sign: 1 },
  MATCH_WIN: { label: 'Match gagné', sign: 1 },
  ADMIN_CREDIT: { label: 'Crédit admin', sign: 1 },
  REFUND: { label: 'Remboursement', sign: 1 },
  PURCHASE: { label: 'Achat', sign: -1 },
  COACHING_COMPLETED: { label: 'Coaching', sign: 0 },
};
