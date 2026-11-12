// Expo replaces process.env.EXPO_PUBLIC_* at build time; this tells TypeScript the shape without pulling in Node types.
declare const process: { env: Record<string, string | undefined> }
