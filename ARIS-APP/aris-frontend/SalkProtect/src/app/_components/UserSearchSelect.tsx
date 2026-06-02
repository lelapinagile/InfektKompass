"use client";

import { useState, useEffect } from "react";
import useSWRMutation from "swr/mutation";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import style from "@/styles/admin.module.css";

interface User {
  userId: number;
  firstname: string;
  lastname: string;
  email: string;
}

interface Props {
  onSelect: (user: User) => void;
  placeholder?: string;
  autoClear?: boolean; // clear input after selection?
}

export default function UserSearchSelect({ onSelect, placeholder = "Search user...", autoClear = false }: Props) {
  const fetchWithCsrf = useFetchWithCsrf();
  const [query, setQuery] = useState("");
  const [showDropdown, setShowDropdown] = useState(false);

  // Define the search fetcher
  // FIXED: Renamed variables to match the JSX (results, isMutating)
  const { data: results, trigger: searchTrigger, isMutating } = useSWRMutation(
    "/api/users/search",
    async (url, { arg }: { arg: string }) => {
      const body = { 
        page: 0, 
        size: 20, 
        firstname: "", 
        lastname: "",
        email: arg, // FIXED: Strict email search, no conditional logic
        sortBy: "email", 
        ascending: true 
      };
      
      const res = await fetchWithCsrf(url, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
      });
      return res.json();
    }
  );

  // Debounce search input
  useEffect(() => {
    const timer = setTimeout(() => {
      if (query.length >= 2) {
        // FIXED: Using searchTrigger (the renamed trigger)
        searchTrigger(query);
        setShowDropdown(true);
      } else {
        setShowDropdown(false);
      }
    }, 400); // 400ms delay

    return () => clearTimeout(timer);
  }, [query, searchTrigger]);

  const handleSelect = (user: User) => {
    onSelect(user);
    setShowDropdown(false);
    if (autoClear) {
      setQuery("");
    } else {
      setQuery(`${user.firstname} ${user.lastname}`);
    }
  };

  return (
    <div className={style.searchContainer} style={{ position: 'relative' }}>
      <input
        type="text"
        className={style.searchInput}
        placeholder={placeholder}
        value={query}
        onChange={(e) => setQuery(e.target.value)}
        onFocus={() => query.length >= 2 && setShowDropdown(true)}
        // Delay blur to allow click event on dropdown items
        onBlur={() => setTimeout(() => setShowDropdown(false), 200)} 
      />
      
      {showDropdown && results && results.length > 0 && (
        <div className={style.dropdownResults}>
          {results.map((user: User) => (
            <div
              key={user.userId}
              className={style.dropdownItem}
              onClick={() => handleSelect(user)}
            >
              <div className={style.itemMain}>{user.firstname} {user.lastname}</div>
              <div className={style.itemSub}>{user.email}</div>
            </div>
          ))}
        </div>
      )}

      {showDropdown && results && results.length === 0 && !isMutating && (
        <div className={style.dropdownResults}>
          <div className={style.dropdownItem} style={{cursor: 'default', color: '#999'}}>
            No users found.
          </div>
        </div>
      )}
    </div>
  );
}