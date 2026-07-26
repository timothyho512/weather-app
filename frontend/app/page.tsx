import { Suspense } from "react";
import { SearchExperience } from "@/components/SearchExperience";

// "/" — search a place, see its forecast (docs/FRONTEND.md §3). The interactive work lives in
// SearchExperience; it reads the initial selection from the URL (a favourite card links here with
// coordinates), so it's wrapped in Suspense as Next requires for useSearchParams.
export default function SearchPage() {
  return (
    <Suspense>
      <SearchExperience />
    </Suspense>
  );
}
