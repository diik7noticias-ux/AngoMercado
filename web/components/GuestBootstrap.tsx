"use client";

import { useEffect } from "react";
import { getOrCreateGuestId } from "@/lib/guest";

export default function GuestBootstrap() {
  useEffect(() => {
    getOrCreateGuestId();
  }, []);

  return null;
}
