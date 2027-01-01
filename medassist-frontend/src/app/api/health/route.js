export const dynamic = "force-dynamic";

export async function GET() {
  return Response.json(
    {
      status: "ok",
      service: "medassist-frontend",
      timestamp: new Date().toISOString(),
    },
    { status: 200 }
  );
}
