export function acceptAiSequence(lastSequence: number, incomingSequence: number): 'accept' | 'duplicate' | 'gap' {
  if (incomingSequence <= lastSequence) return 'duplicate'
  if (lastSequence >= 0 && incomingSequence !== lastSequence + 1) return 'gap'
  return 'accept'
}
