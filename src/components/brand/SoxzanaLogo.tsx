"use client";

import React from "react";

interface SoxzanaLogoProps {
  size?: "sm" | "md" | "lg";
  className?: string;
}

export function SoxzanaLogo({ size = "md", className = "" }: SoxzanaLogoProps) {
  const sizeClass =
    size === "sm"
      ? "text-xl leading-none"
      : size === "lg"
        ? "text-4xl leading-none"
        : "text-2xl leading-none";

  const dotSize =
    size === "sm"
      ? "w-1.5 h-1.5 ml-0.5 mb-0.5"
      : size === "lg"
        ? "w-2.5 h-2.5 ml-1 mb-1"
        : "w-2 h-2 ml-0.5 mb-0.5";

  return (
    <span
      className={`inline-flex items-end font-editorial font-bold tracking-tight select-none ${sizeClass} ${className}`}
      style={{ color: "var(--text-primary)" }}
      aria-label="SözXana"
    >
      SözXana
      <span
        aria-hidden="true"
        className={`inline-block shrink-0 ${dotSize}`}
        style={{ backgroundColor: "var(--accent-primary)" }}
      />
    </span>
  );
}
