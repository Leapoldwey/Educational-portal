import { useLocation, useNavigate } from 'react-router-dom'

export function usePreservedBack(fallbackPath: string, storageKey?: string) {
  const navigate = useNavigate()
  const location = useLocation()

  return () => {
    const fromState = location.state?.from
    if (fromState?.pathname) {
      navigate(fromState.pathname + (fromState.search || ''))
      return
    }

    if (storageKey) {
      const saved = sessionStorage.getItem(storageKey)
      if (saved) {
        navigate(saved)
        return
      }
    }

    navigate(fallbackPath)
  }
}
