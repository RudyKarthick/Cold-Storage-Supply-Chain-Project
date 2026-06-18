function corridorPosition(id: string): { lat: number; lng: number } {
  let hash = 0;
  for (let i = 0; i < id.length; i++) {
    hash = (hash * 31 + id.charCodeAt(i)) >>> 0;
  }
  const t = (hash % 1000) / 1000;
  return {
    lat: 4.7 + t * (25.7 - 4.7),
    lng: -74.0 + t * (-80.1 - -74.0)
  };
}

export function getContainerPosition(containerId: string): { lat: number; lng: number } {
  return corridorPosition(containerId);
}
