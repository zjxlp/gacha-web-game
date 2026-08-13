export const ElementType = {
    Wind: '风',
    Fire: '火',
    Water: '水',
    Earth: '土',
} as const;
export type ElementType = (typeof ElementType)[keyof typeof ElementType];

export const Rarity = {
    COMMON: 1,
    RARE: 2,
    EPIC: 3,
    LEGENDARY: 4,
    MYTHIC: 5,
} as const;
export type Rarity = (typeof Rarity)[keyof typeof Rarity];

export interface Character {
    characterId: number;
    name: string;
    rarity: Rarity;
    element: ElementType;
    attack: number;
    defense: number;
    hp: number;
    skillDesc: string;
    extraData: string;
    iconUrl: string;
    character1Url: string;
    level: number;
    experience: number;
    evolutionLevel: number;
    friendship: number;
    power: number;
}