export function ComingSoonPage({ page }: { page: string }) {
  return (
    <main className="coming-soon">
      <span className="eyebrow">Coming soon</span>
      <h2>{page}</h2>
      <p>This milestone only implements the live fleet map. This slot is reserved for the next console pass.</p>
    </main>
  );
}
