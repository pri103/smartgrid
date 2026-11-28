import { Role, User } from '../types';

export interface DecodedToken {
  sub: string;
  role: Role;
  userId?: number;
  exp?: number;
  iat?: number;
}

export function parseJwt(token: string): DecodedToken | null {
  try {
    const parts = token.split('.');
    if (parts.length !== 3) return null;

    // Decode Base64URL
    let base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    while (base64.length % 4 !== 0) {
      base64 += '=';
    }

    const jsonPayload = decodeURIComponent(
      atob(base64)
        .split('')
        .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
        .join('')
    );

    const payload = JSON.parse(jsonPayload);
    return {
      sub: payload.sub || payload.username || '',
      role: (payload.role as Role) || 'USER',
      userId: payload.userId ? Number(payload.userId) : undefined,
      exp: payload.exp,
      iat: payload.iat,
    };
  } catch (e) {
    return null;
  }
}

export function isTokenExpired(token: string): boolean {
  const decoded = parseJwt(token);
  if (!decoded || !decoded.exp) return false;
  // Exp is in seconds, convert to ms
  return decoded.exp * 1000 <= Date.now();
}

export function extractUserFromToken(token: string, emailFallback = ''): User | null {
  const decoded = parseJwt(token);
  if (!decoded) return null;
  return {
    id: decoded.userId,
    username: decoded.sub,
    email: emailFallback,
    role: decoded.role,
  };
}
