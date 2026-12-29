export const AVATAR_COUNT = 24;
const DELETED_NAME = 'Joueur supprimé';

/** Avatar d'un joueur : tiré « au hasard » parmi 24 images, mais toujours le même pour un identifiant donné. */
export function avatarUrl(id: string, name?: string): string {
  if (name === DELETED_NAME) return '/avatars/deleted.svg';
  let h = 7;
  for (const c of id) h = (h * 33 + c.charCodeAt(0)) >>> 0;
  return `/avatars/av-${String((h % AVATAR_COUNT) + 1).padStart(2, '0')}.svg`;
}
