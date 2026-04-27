export interface AlloyState {
  goldCarat: number;
  goldWeight: number;
  alloyCarat: number;
  alloyWeight: number;
  targetCarat: number;
  totalWeight: number;
}

// Added ImageSize type used in AIDesignGenerator.tsx to resolve import error
export type ImageSize = '1K' | '2K' | '4K';

// Added ChatMessage interface used in ExpertChatBot.tsx to resolve import error
export interface ChatMessage {
  role: 'user' | 'model';
  text: string;
}

declare global {
  interface AIStudio {
    hasSelectedApiKey: () => Promise<boolean>;
    openSelectKey: () => Promise<void>;
  }

  interface Window {
    // Remove 'readonly' modifier to match the global definition of 'aistudio' in the environment.
    aistudio: AIStudio;
    webkitAudioContext: typeof AudioContext;
  }
}