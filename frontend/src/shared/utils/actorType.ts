const ACTOR_TYPE_KEY = 'portal_actor_type'

export type ActorType = 'TUTOR' | 'STUDENT'

export function getActorType(): ActorType | null {
  const value = localStorage.getItem(ACTOR_TYPE_KEY)
  if (value === 'TUTOR' || value === 'STUDENT') return value
  return null
}

export function setActorType(value: ActorType) {
  localStorage.setItem(ACTOR_TYPE_KEY, value)
}

export function clearActorType() {
  localStorage.removeItem(ACTOR_TYPE_KEY)
}
