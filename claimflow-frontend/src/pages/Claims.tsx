import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import "./Claims.css";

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
    <main className="claims-screen">
      <section className="claims-panel" aria-labelledby="claims-title">
        <header className="claims-header">
          <div className="claims-brand">ClaimFlow</div>
          <h1 id="claims-title">Claims</h1>
          <p>View your submitted claims and their current status.</p>
        </header>
        <div className="claims-list">
          <h2>Claims List</h2>
          {isLoading && <p role="status">Loading claims…</p>}
          {error && <p className="claims-error" role="alert">{error}</p>}
          {!isLoading && !error && claims.length === 0 && <p className="claims-empty">No claims available.</p>}
          {!isLoading && !error && claims.length > 0 && (
            <ul>
              {claims.map((claim) => (
                <li key={claim.id}>
                  <div>
                    <span className="claim-label">Claim number</span>
                    <strong>{claim.claimNumber}</strong>
                  </div>
                  <span className="claim-status">{claim.status}</span>
                </li>
              ))}
            </ul>
          )}
        </div>
      </section>
    </main>
  );
}

export default Claims;
