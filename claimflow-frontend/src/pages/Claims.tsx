import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

type Claim = {
  id: number;
  claimNumber: string;
  status: string;
  submittedAt: string;
};

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080";

function Claims() {
  const navigate = useNavigate();
  const [claims, setClaims] = useState<Claim[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    const loadClaims = async () => {
      try {
        const response = await fetch(`${API_BASE_URL}/api/claims`, {
          credentials: "include",
        });

        if (response.status === 401 || response.status === 403) {
          navigate("/", { replace: true });
          return;
        }

        if (!response.ok) {
          throw new Error("Could not load claims. Please try again.");
        }

        setClaims(await response.json());
      } catch (loadError) {
        setError(loadError instanceof Error ? loadError.message : "Could not load claims.");
      } finally {
        setIsLoading(false);
      }
    };

    void loadClaims();
  }, [navigate]);

  return (
    <div className="claims-container">
      <h1>Claims</h1>
      <p>Welcome to ClaimFlow</p>

      <div className="claims-list">
        <h3>Claims List</h3>
        {isLoading && <p role="status">Loading claims…</p>}
        {error && <p role="alert">{error}</p>}
        {!isLoading && !error && claims.length === 0 && <p>No claims available.</p>}
        {!isLoading && !error && claims.length > 0 && (
          <ul>
            {claims.map((claim) => (
              <li key={claim.id}>
                {claim.claimNumber} — {claim.status}
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}

export default Claims;
