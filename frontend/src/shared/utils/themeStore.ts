import { create } from 'zustand'

type ThemeMode = 'light' | 'dark'

interface ThemeState {
  themeMode: ThemeMode
  toggleTheme: () => void
  setThemeMode: (mode: ThemeMode) => void
}

export const useThemeStore = create<ThemeState>((set) => ({
  themeMode: (localStorage.getItem('flowora-theme') as ThemeMode) || 'light',
  toggleTheme: () =>
    set((state) => {
      const newMode = state.themeMode === 'light' ? 'dark' : 'light'
      localStorage.setItem('flowora-theme', newMode)
      return { themeMode: newMode }
    }),
  setThemeMode: (mode) => {
    localStorage.setItem('flowora-theme', mode)
    set({ themeMode: mode })
  },
}))
