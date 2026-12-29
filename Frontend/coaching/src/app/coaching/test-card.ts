/** Saisie d'une carte en paiement simulé : tout se passe dans le navigateur, le serveur ne reçoit que « acceptée » ou « refusée ». */
const TEST_CARDS: Record<string, string> = {
  '4242424242424242': 'pm_card_visa',
  '4000000000000002': 'pm_card_chargeDeclined',
};

const digits = (text: string, max: number) => text.replace(/\D/g, '').slice(0, max);

export const formatNumber = (text: string) => digits(text, 16).replace(/(\d{4})(?=\d)/g, '$1 ');

export const formatExpiry = (text: string) => digits(text, 4).replace(/^(\d{2})(?=\d)/, '$1 / ');

export function checkTestCard(number: string, expiry: string, cvc: string, today = new Date()): { method: string } | { error: string } {
  const card = digits(number, 16);
  if (card.length < 16) return { error: 'Le numéro de carte est incomplet.' };
  if (!TEST_CARDS[card]) return { error: "Paiement simulé : utilise une carte de test, pas une vraie carte." };
  const date = digits(expiry, 4);
  const month = Number(date.slice(0, 2));
  if (date.length < 4 || month < 1 || month > 12) return { error: "La date d'expiration est incomplète." };
  // une carte est valable jusqu'à la fin du mois indiqué
  if (new Date(2000 + Number(date.slice(2)), month, 1) <= today) return { error: 'La carte est expirée.' };
  if (digits(cvc, 3).length < 3) return { error: 'Le CVC est incomplet.' };
  return { method: TEST_CARDS[card] };
}
