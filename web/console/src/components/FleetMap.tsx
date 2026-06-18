import { useEffect, useMemo, useRef } from 'react';
import maplibregl, {
  type LngLatLike,
  type Map as MapLibreMap,
  type Marker,
  type StyleSpecification
} from 'maplibre-gl';
import type { ContainerSummary, RiskLevel } from '../api/types';
import { getContainerPosition } from '../data/containerLocations';

interface FleetMapProps {
  containers: ContainerSummary[];
  selectedContainerId: string | null;
  onSelect: (container: ContainerSummary) => void;
}

const markerClassByRisk: Record<RiskLevel, string> = {
  SAFE: 'marker-safe',
  WARNING: 'marker-warning',
  CRITICAL: 'marker-critical'
};

const osmRasterStyle: StyleSpecification = {
  version: 8,
  sources: {
    osm: {
      type: 'raster',
      tiles: ['https://tile.openstreetmap.org/{z}/{x}/{y}.png'],
      tileSize: 256,
      attribution: '© OpenStreetMap contributors'
    }
  },
  layers: [{ id: 'osm', type: 'raster', source: 'osm' }]
};

function markerElement(container: ContainerSummary, selected: boolean): HTMLElement {
  const element = document.createElement('button');
  element.type = 'button';
  element.className = `fleet-marker ${container.telemetryLost ? 'marker-lost' : markerClassByRisk[container.riskLevel]} ${
    selected ? 'selected' : ''
  }`;
  element.setAttribute('aria-label', `${container.containerId} ${container.riskLevel}`);
  return element;
}

function containerPosition(container: ContainerSummary): LngLatLike {
  if (container.latitude !== null && container.longitude !== null) {
    return { lat: container.latitude, lng: container.longitude };
  }
  return getContainerPosition(container.containerId) as LngLatLike;
}

export function FleetMap({ containers, selectedContainerId, onSelect }: FleetMapProps) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<MapLibreMap | null>(null);
  const markersRef = useRef<Marker[]>([]);

  const sortedContainers = useMemo(
    () => [...containers].sort((left, right) => left.containerId.localeCompare(right.containerId)),
    [containers]
  );

  useEffect(() => {
    if (!containerRef.current || mapRef.current) {
      return;
    }

    mapRef.current = new maplibregl.Map({
      container: containerRef.current,
      style: osmRasterStyle,
      center: [-75, 15],
      zoom: 4
    });
    mapRef.current.addControl(new maplibregl.NavigationControl({ visualizePitch: false }), 'top-right');
  }, []);

  useEffect(() => {
    const map = mapRef.current;
    if (!map) {
      return;
    }

    markersRef.current.forEach((marker) => marker.remove());
    markersRef.current = sortedContainers.map((container) => {
      const selected = container.containerId === selectedContainerId;
      const element = markerElement(container, selected);
      element.addEventListener('click', () => onSelect(container));
      return new maplibregl.Marker({ element, anchor: 'center' })
        .setLngLat(containerPosition(container))
        .addTo(map);
    });

    if (sortedContainers.length > 0) {
      const bounds = new maplibregl.LngLatBounds();
      sortedContainers.forEach((container) => bounds.extend(containerPosition(container)));
      map.fitBounds(bounds, { padding: 80, maxZoom: 5, duration: 500 });
    }
  }, [onSelect, selectedContainerId, sortedContainers]);

  return <div className="map-canvas" ref={containerRef} />;
}
