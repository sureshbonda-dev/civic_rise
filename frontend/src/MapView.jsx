import { useEffect, useMemo, useRef } from "react";
import L from "leaflet";
import "leaflet/dist/leaflet.css";

const DEFAULT_CENTER = [20.5937, 78.9629];

export default function MapView({ reports, admin, large = false }) {
  const elementRef = useRef(null);
  const mapRef = useRef(null);
  const layerRef = useRef(null);

  const groups = useMemo(() => {
    const grouped = new Map();
    reports.forEach((report) => {
      const primaryId = report.primaryReportId || report.id;
      if (!grouped.has(primaryId)) grouped.set(primaryId, []);
      grouped.get(primaryId).push(report);
    });
    return grouped;
  }, [reports]);

  const clusterCount = useMemo(() => {
    let count = 0;
    groups.forEach((members) => {
      const supportCount = Math.max(...members.map((report) => Number(report.supportCount) || 1));
      if (members.length > 1 || supportCount > 1) count += 1;
    });
    return count;
  }, [groups]);

  useEffect(() => {
    if (!elementRef.current || mapRef.current) return undefined;

    const map = L.map(elementRef.current, { scrollWheelZoom: false, zoomControl: true })
      .setView(DEFAULT_CENTER, 5);
    L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
      maxZoom: 19,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
    }).addTo(map);
    mapRef.current = map;
    layerRef.current = L.layerGroup().addTo(map);
    const resize = window.setTimeout(() => map.invalidateSize(), 80);

    return () => {
      window.clearTimeout(resize);
      map.remove();
      mapRef.current = null;
      layerRef.current = null;
    };
  }, []);

  useEffect(() => {
    const map = mapRef.current;
    const layer = layerRef.current;
    if (!map || !layer) return;

    layer.clearLayers();
    const validReports = reports.filter((report) =>
      Number.isFinite(Number(report.latitude)) && Number.isFinite(Number(report.longitude))
      && Math.abs(Number(report.latitude)) <= 90 && Math.abs(Number(report.longitude)) <= 180);
    const bounds = [];

    groups.forEach((members) => {
      const primary = members.find((report) => !report.primaryReportId) || members[0];
      const supporterCount = Math.max(...members.map((report) => Number(report.supportCount) || 1));
      if (members.length > 1 || supporterCount > 1) {
        L.circle([Number(primary.latitude), Number(primary.longitude)], {
          radius: 75,
          color: "#b77a2d",
          weight: 2,
          opacity: 0.9,
          fillColor: "#e5b86b",
          fillOpacity: 0.18,
          interactive: false,
        }).addTo(layer);
      }
    });

    validReports.forEach((report) => {
      const primaryId = report.primaryReportId || report.id;
      const members = groups.get(primaryId) || [report];
      const supporterCount = Math.max(...members.map((item) => Number(item.supportCount) || 1));
      const isLinked = Boolean(report.primaryReportId);
      const markerText = isLinked ? "↳" : supporterCount > 1 ? String(supporterCount) : "•";
      const icon = L.divIcon({
        className: "civicrise-marker-wrap",
        html: `<span class="civicrise-map-marker ${isLinked ? "is-linked" : supporterCount > 1 ? "is-cluster" : "is-primary"}"><span>${markerText}</span></span>`,
        iconSize: [36, 36],
        iconAnchor: [18, 18],
      });
      const marker = L.marker([Number(report.latitude), Number(report.longitude)], { icon }).addTo(layer);

      const popup = document.createElement("div");
      popup.className = "map-popup";
      const title = document.createElement("strong");
      title.textContent = report.title || "Civic issue";
      const category = document.createElement("span");
      category.textContent = String(report.category || "OTHER").replaceAll("_", " ");
      const status = document.createElement("span");
      status.textContent = String(report.status || "SUBMITTED").replaceAll("_", " ");
      const location = document.createElement("small");
      location.textContent = `${Number(report.latitude).toFixed(5)}, ${Number(report.longitude).toFixed(5)}`;
      popup.append(title, category, status, location);
      if (!isLinked && (supporterCount > 1 || members.length > 1)) {
        const support = document.createElement("b");
        support.textContent = `${supporterCount} ${supporterCount === 1 ? "resident" : "residents"} · ${members.length} nearby reports`;
        popup.append(support);
      }
      marker.bindPopup(popup);
      bounds.push([Number(report.latitude), Number(report.longitude)]);
    });

    if (bounds.length === 1) map.setView(bounds[0], 16);
    else if (bounds.length > 1) map.fitBounds(bounds, { padding: [36, 36], maxZoom: 16 });
    else map.setView(DEFAULT_CENTER, 5);
    const resize = window.setTimeout(() => map.invalidateSize(), 50);
    return () => window.clearTimeout(resize);
  }, [groups, reports]);

  const primaryCount = admin ? reports.filter((report) => !report.primaryReportId).length : reports.length;

  return (
    <div className={`civicrise-map-card ${large ? "map-card-large" : ""}`}>
      <div className="map-topline">
        <div className="map-summary">
          <span><strong>{primaryCount}</strong> {admin ? "primary issues" : "your reports"}</span>
          <span className="map-summary-divider" />
          <span><strong>{clusterCount}</strong> nearby {clusterCount === 1 ? "cluster" : "clusters"}</span>
        </div>
        <div className="map-legend" aria-label="Map legend">
          <span><i className="legend-dot legend-primary" /> Primary</span>
          <span><i className="legend-dot legend-linked" /> Linked report</span>
          <span><i className="legend-ring" /> 75 m cluster</span>
        </div>
      </div>
      <div className="civicrise-map" ref={elementRef} role="application" aria-label="Map of civic reports" />
      <div className="map-footnote"><span>⌖</span> Select a marker to view its report. Cluster rings highlight nearby reports within 75 m.</div>
    </div>
  );
}
