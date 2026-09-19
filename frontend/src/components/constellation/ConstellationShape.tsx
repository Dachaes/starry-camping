"use client";

import { useMemo } from "react";

import Spinner from "@/components/common/Spinner";
import { useConstellationLines } from "@/hooks/use-constellation-lines";

import styles from "./ConstellationShape.module.scss";

import type {
  ConstellationItem,
  ConstellationLineGroup,
  ConstellationLinePoint,
} from "@/api/constellations";

type ConstellationShapeProps = {
  constellation: ConstellationItem | null;
};

type ProjectedPoint = ConstellationLinePoint & {
  x: number;
  y: number;
};

type ProjectedLine = Omit<ConstellationLineGroup, "points"> & {
  points: ProjectedPoint[];
};

type AmbientStar = {
  x: number;
  y: number;
  r: number;
  delay: string;
  duration: string;
};

const TITLE = "별자리 형태";
const LOAD_ERROR = "별자리 선 정보를 불러오지 못했습니다.";
const NO_LINE_MESSAGE = "이 별자리의 선 정보가 없습니다.";

const VIEWBOX_WIDTH = 520;
const VIEWBOX_HEIGHT = 320;
const PADDING = 34;
const AMBIENT_STARS: AmbientStar[] = [
  { x: 28, y: 38, r: 0.9, delay: "120ms", duration: "3.2s" },
  { x: 74, y: 92, r: 1.1, delay: "680ms", duration: "4.1s" },
  { x: 112, y: 34, r: 0.8, delay: "1120ms", duration: "3.7s" },
  { x: 156, y: 218, r: 1, delay: "260ms", duration: "4.6s" },
  { x: 204, y: 68, r: 0.7, delay: "1560ms", duration: "3.4s" },
  { x: 248, y: 274, r: 1.2, delay: "820ms", duration: "5s" },
  { x: 286, y: 128, r: 0.8, delay: "440ms", duration: "3.8s" },
  { x: 324, y: 36, r: 1, delay: "1780ms", duration: "4.4s" },
  { x: 368, y: 236, r: 0.9, delay: "960ms", duration: "3.5s" },
  { x: 408, y: 94, r: 1.1, delay: "320ms", duration: "4.8s" },
  { x: 456, y: 178, r: 0.8, delay: "1320ms", duration: "3.9s" },
  { x: 492, y: 48, r: 1, delay: "540ms", duration: "4.2s" },
  { x: 46, y: 268, r: 0.7, delay: "1880ms", duration: "3.6s" },
  { x: 132, y: 154, r: 0.8, delay: "740ms", duration: "4.7s" },
  { x: 228, y: 182, r: 0.7, delay: "1480ms", duration: "3.3s" },
  { x: 342, y: 166, r: 0.9, delay: "1040ms", duration: "4.5s" },
  { x: 436, y: 288, r: 0.8, delay: "220ms", duration: "3.8s" },
  { x: 508, y: 246, r: 0.7, delay: "1640ms", duration: "4.9s" },
];

function normalizeRaValues(points: ConstellationLinePoint[]) {
  const raValues = points.map((point) => point.raDeg);
  const minRa = Math.min(...raValues);
  const maxRa = Math.max(...raValues);
  const crossesZero = maxRa - minRa > 180;

  return points.map((point) => ({
    ...point,
    normalizedRa: crossesZero && point.raDeg < 180 ? point.raDeg + 360 : point.raDeg,
  }));
}

function projectLines(lines: ConstellationLineGroup[]): ProjectedLine[] {
  const flatPoints = lines.flatMap((line) => line.points);

  if (flatPoints.length === 0) {
    return [];
  }

  const pointsWithRa = normalizeRaValues(flatPoints);
  const raMap = new Map(
    pointsWithRa.map((point) => [`${point.hipId}-${point.pointNo}-${point.raDeg}`, point.normalizedRa]),
  );
  const raValues = pointsWithRa.map((point) => point.normalizedRa);
  const decValues = flatPoints.map((point) => point.decDeg);
  const minRa = Math.min(...raValues);
  const maxRa = Math.max(...raValues);
  const minDec = Math.min(...decValues);
  const maxDec = Math.max(...decValues);
  const raRange = Math.max(maxRa - minRa, 1);
  const decRange = Math.max(maxDec - minDec, 1);
  const drawWidth = VIEWBOX_WIDTH - PADDING * 2;
  const drawHeight = VIEWBOX_HEIGHT - PADDING * 2;

  return lines.map((line) => ({
    ...line,
    points: line.points.map((point) => {
      const mapKey = `${point.hipId}-${point.pointNo}-${point.raDeg}`;
      const normalizedRa = raMap.get(mapKey) ?? point.raDeg;
      const x = PADDING + (1 - (normalizedRa - minRa) / raRange) * drawWidth;
      const y = PADDING + (1 - (point.decDeg - minDec) / decRange) * drawHeight;

      return {
        ...point,
        x,
        y,
      };
    }),
  }));
}

export default function ConstellationShape({
  constellation,
}: ConstellationShapeProps) {
  const { data = [], isLoading, isError, error } = useConstellationLines();

  const selectedLines = useMemo(() => {
    if (!constellation) {
      return [];
    }

    return (
      data.find((item) => item.constellationCode === constellation.code)?.lines ?? []
    );
  }, [constellation, data]);

  const projectedLines = useMemo(
    () => projectLines(selectedLines),
    [selectedLines],
  );
  const stars = projectedLines.flatMap((line) => line.points);

  return (
    <section className={styles.section}>

      {constellation && isLoading && <Spinner label="" />}
      {constellation && isError && (
        <p className={styles.error}>
          {LOAD_ERROR} {error instanceof Error ? error.message : ""}
        </p>
      )}

      {!constellation && <div className={styles.placeholder} />}

      {constellation && !isLoading && !isError && projectedLines.length === 0 && (
        <p className={styles.empty}>{NO_LINE_MESSAGE}</p>
      )}

      {constellation && !isLoading && !isError && projectedLines.length > 0 && (
        <svg
          className={styles.sky}
          role="img"
          viewBox={`0 0 ${VIEWBOX_WIDTH} ${VIEWBOX_HEIGHT}`}
          aria-label={`${constellation.koreanName} ${TITLE}`}
        >
          {AMBIENT_STARS.map((star, index) => (
            <circle
              className={styles.ambientStar}
              cx={star.x}
              cy={star.y}
              key={`${star.x}-${star.y}-${index}`}
              r={star.r}
              style={{
                animationDelay: star.delay,
                animationDuration: star.duration,
              }}
            />
          ))}

          {projectedLines.map((line) => (
            <polyline
              fill="none"
              key={line.lineNo}
              points={line.points.map((point) => `${point.x},${point.y}`).join(" ")}
            />
          ))}

          {stars.map((star, index) => (
            <circle
              key={`${star.hipId ?? "star"}-${star.pointNo}-${index}`}
              cx={star.x}
              cy={star.y}
              r={star.hipId ? 3.2 : 2.4}
            />
          ))}
        </svg>
      )}
    </section>
  );
}
