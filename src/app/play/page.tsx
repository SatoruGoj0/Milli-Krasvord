import React, { Suspense } from "react";
import { PlayGameClient } from "@/components/game/PlayGameClient";

export default function PlayPage() {
  return (
    <Suspense
      fallback={
        <div className="h-[100dvh] flex items-center justify-center text-sm">
          Krossvord yüklənir...
        </div>
      }
    >
      <PlayGameClient />
    </Suspense>
  );
}
