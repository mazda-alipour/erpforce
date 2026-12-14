// SearchBox: pushes to /blog/search?q=... (the results page is server-rendered).
"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";

export default function SearchBox({ initial = "" }: { initial?: string }) {
  const router = useRouter();
  const [query, setQuery] = useState(initial);

  function submit(event: React.FormEvent) {
    event.preventDefault();
    const value = query.trim();
    if (value) router.push(`/blog/search?q=${encodeURIComponent(value)}`);
  }

  return (
    <form className="newsletter" role="search" onSubmit={submit}>
      <input
        aria-label="جستجو در وبلاگ"
        placeholder="جستجو در مقالات..."
        value={query}
        onChange={(event) => setQuery(event.target.value)}
      />
      <button className="btn secondary" type="submit">جستجو</button>
    </form>
  );
}
