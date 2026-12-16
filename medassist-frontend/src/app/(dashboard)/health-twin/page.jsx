"use client";
import { useState } from "react";
import { motion } from "framer-motion";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Heart, Activity, Droplets, Brain, Moon, TrendingUp, TrendingDown, Target, Shield, Apple, Dumbbell, Loader2, Database } from "lucide-react";
import { AreaChart, Area, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, RadialBarChart, RadialBar } from "recharts";
import { GlowCard, HealthScoreRing, RiskBadge, AIOrb, PageTransition, SectionHeader } from "@/components/common";
import { healthApi } from "@/lib/api";
import { buildTrendChartSeries, summarizeTrendSeries, formatMetricValue, getRangeCutoffIso, METRIC_META } from "@/lib/trendChart";
import { cmToInches, inchesToCm, kgToLbs, lbsToKg } from "@/lib/units";
import { useAuthStore } from "@/store/auth.store";

const lifestyleIcons = {
  Nutrition: Apple,
  Exercise: Dumbbell,
  Sleep: Moon,
  Mental: Brain,
  Hydration: Droplets,
  Vitals: Heart,
};

const lifestyleColors = {
  Nutrition: "#10b981",
  Exercise: "#6366f1",
  Sleep: "#8b5cf6",
  Mental: "#06b6d4",
  Hydration: "#f59e0b",
  Vitals: "#ef4444",
};

export default function HealthTwinPage() {
  const { user } = useAuthStore();
  
  const { data: twinData, isLoading, error } = useQuery({
    queryKey: ["health-twin"],
    queryFn: healthApi.getHealthTwin,
    retry: 1,
  });

  if (isLoading) {
    return (
      <div className="flex flex-col items-center justify-center min-h-[60vh]">
        <div className="relative mb-6">
          <AIOrb size={80} />
          <motion.div animate={{ rotate: 360 }} transition={{ duration: 3, repeat: Infinity, ease: "linear" }} className="absolute inset-0 rounded-full border-t-2 border-primary" />
        </div>
        <h2 className="text-xl font-bold text-foreground">Syncing Health Twin...</h2>
        <p className="text-muted-foreground mt-2">Connecting to MedAssist AI Core</p>
      </div>
    );
  }

  // Handle empty state gracefully
  const isDataEmpty = !twinData || (
    twinData.healthScore == null &&
    !twinData.sleepData &&
    !twinData.activityData &&
    !twinData.nutritionData &&
    !twinData.bodyMetrics &&
    !(twinData.trends?.length) &&
    !(twinData.healthTrends?.length) &&
    !(twinData.aiInsights?.length) &&
    !(twinData.recommendations?.length)
  );
  
  if (isDataEmpty) {
    return (
      <PageTransition className="space-y-6">
        <div className="flex flex-col items-center justify-center py-10 max-w-lg mx-auto text-center">
          <div className="w-20 h-20 bg-muted/50 rounded-full flex items-center justify-center mb-6">
            <Database className="w-10 h-10 text-muted-foreground opacity-50" />
          </div>
          <h2 className="text-2xl font-bold text-foreground">No Health Data Found</h2>
          <p className="text-muted-foreground mt-2 mb-6">
            Your AI Health Twin needs data to activate. Upload medical reports or enter your vitals manually to generate your personalized health replica.
          </p>
          <a href="/reports" className="btn-neon px-6 py-3 rounded-xl font-semibold text-white">
            Upload Medical Report
          </a>
        </div>
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <ManualHealthObservationCard />
          <BodyMetricsEntryCard bodyMetrics={null} />
        </div>
      </PageTransition>
    );
  }

  const { healthScore, riskLevel, lifestyleScore, lifestyleScores, riskIndicators, bodyMetrics, aiInsights, recommendations } = twinData;

  const lifestyleArray = lifestyleScores && typeof lifestyleScores === "object"
    ? Object.entries(lifestyleScores).map(([key, value]) => ({
        name: key,
        score: value,
        color: lifestyleColors[key] || "#06b6d4",
        icon: lifestyleIcons[key] || Activity,
      }))
    : typeof lifestyleScore === "number"
      ? [{
          name: "Overall Lifestyle",
          score: lifestyleScore,
          color: "#06b6d4",
          icon: Activity,
        }]
      : [];

  const radialData = lifestyleArray.map((s) => ({ name: s.name, value: s.score, fill: s.color }));

  // Convert map to array for body metrics
  const metricsArray = bodyMetrics ? Object.entries(bodyMetrics).map(([key, val], i) => {
    const icons = [Target, Activity, Shield, Droplets];
    const colors = ["text-cyan-400", "text-indigo-400", "text-emerald-400", "text-red-400"];
    return {
      label: key,
      value: val,
      icon: icons[i % icons.length],
      color: colors[i % colors.length]
    };
  }) : [];

  return (
    <PageTransition>
      <div className="max-w-[1400px] mx-auto space-y-6">
        {/* ── Page Header ───────────────────────────────────────────── */}
        <div className="flex items-start justify-between">
          <div>
            <div className="flex items-center gap-2 mb-2">
              <AIOrb size={32} />
              <span className="text-xs font-semibold text-primary bg-primary/10 border border-primary/20 rounded-full px-3 py-1">
                AI Health Twin
              </span>
            </div>
            <h1 className="text-2xl font-bold text-foreground">Your Digital Health Twin</h1>
            <p className="text-muted-foreground text-sm mt-1">
              A real-time AI replica of your health — continuously updated with your data.
            </p>
          </div>
          <motion.div animate={{ rotate: [0, 360] }} transition={{ duration: 20, repeat: Infinity, ease: "linear" }} className="w-12 h-12 rounded-full border-2 border-dashed border-primary/40 flex items-center justify-center">
            <Activity className="w-5 h-5 text-primary" />
          </motion.div>
        </div>

        {/* ── Main Twin Visualization ───────────────────────────────── */}
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
          {/* Left: Body Metrics + Score */}
          <GlowCard delay={0} glowColor="cyan" className="flex flex-col items-center text-center">
            <div className="relative w-48 h-56 mb-4">
              <motion.div animate={{ scale: [1, 1.05, 1], opacity: [0.5, 0.8, 0.5] }} transition={{ duration: 3, repeat: Infinity }} className="absolute inset-0 rounded-full border-2 border-primary/30" />
              <div className="absolute inset-0 flex items-center justify-center">
                <div className="relative">
                  <HealthScoreRing score={healthScore} size={140} strokeWidth={10} />
                  <motion.div animate={{ rotate: 360 }} transition={{ duration: 8, repeat: Infinity, ease: "linear" }} className="absolute inset-0 pointer-events-none">
                    <div className="absolute -top-1 left-1/2 -translate-x-1/2 w-3 h-3 rounded-full bg-primary shadow-lg shadow-cyan-500/50" />
                  </motion.div>
                </div>
              </div>
            </div>

            <h2 className="text-lg font-bold text-foreground">Overall Health</h2>
            <p className="text-3xl font-bold gradient-brand-text">{healthScore}%</p>
            <RiskBadge level={riskLevel} className="mt-2" />

            {metricsArray.length > 0 && (
              <div className="mt-5 w-full grid grid-cols-2 gap-2">
                {metricsArray.map((metric) => (
                  <div key={metric.label} className="p-3 rounded-lg bg-muted/50 text-left">
                    <p className="text-[10px] text-muted-foreground">{metric.label}</p>
                    <p className={`text-sm font-bold ${metric.color}`}>{metric.value}</p>
                  </div>
                ))}
              </div>
            )}
          </GlowCard>

          {/* Center: Lifestyle Score Radar */}
          <GlowCard delay={0.08} glowColor="indigo" className="flex flex-col">
            <SectionHeader title="Lifestyle Score" subtitle={`${lifestyleArray.length} wellness dimensions`} />
            <div className="flex-1 flex items-center justify-center">
              <div className="w-full h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <RadialBarChart innerRadius="20%" outerRadius="90%" data={radialData} startAngle={180} endAngle={-180}>
                    <RadialBar dataKey="value" cornerRadius={4} />
                    <Tooltip contentStyle={{ background: "hsl(var(--card))", border: "1px solid hsl(var(--border))", borderRadius: "8px", fontSize: "12px" }} />
                  </RadialBarChart>
                </ResponsiveContainer>
              </div>
            </div>
            <div className="grid grid-cols-3 gap-2 mt-2">
              {lifestyleArray.map((s) => (
                <div key={s.name} className="flex items-center gap-1.5">
                  <div className="w-2 h-2 rounded-full shrink-0" style={{ background: s.color }} />
                  <span className="text-[10px] text-muted-foreground truncate">{s.name}</span>
                  <span className="text-[10px] font-semibold text-foreground">{s.score}</span>
                </div>
              ))}
            </div>
          </GlowCard>

          {/* Right: Risk Indicators */}
          <GlowCard delay={0.12} glowColor="amber">
            <SectionHeader title="Risk Indicators" badge="AI Assessed" />
            <div className="space-y-4">
              {riskIndicators ? Object.entries(riskIndicators).map(([name, level], i) => (
                <motion.div key={name} initial={{ opacity: 0, x: 20 }} animate={{ opacity: 1, x: 0 }} transition={{ delay: 0.2 + i * 0.06 }}>
                  <div className="flex items-center justify-between mb-1.5">
                    <span className="text-sm font-medium text-foreground">{name}</span>
                    <RiskBadge level={level} size="sm" />
                  </div>
                  <div className="h-2 bg-muted rounded-full overflow-hidden">
                    <motion.div initial={{ width: 0 }} animate={{ width: level === "LOW" ? "20%" : level === "MEDIUM" ? "60%" : "95%" }} transition={{ duration: 1, delay: 0.4 + i * 0.1, ease: "easeOut" }} className={`h-full rounded-full ${level === "LOW" ? "bg-emerald-400" : level === "MEDIUM" ? "bg-amber-400" : "bg-red-400"}`} />
                  </div>
                </motion.div>
              )) : (
                <p className="text-sm text-muted-foreground">No risk indicators identified yet.</p>
              )}
            </div>
          </GlowCard>
        </div>

        {/* ── Wellness Dimension Cards ──────────────────────────────── */}
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
          {lifestyleArray.map((score, i) => (
            <WellnessDimensionCard key={score.name} data={score} delay={i * 0.05} />
          ))}
        </div>

        {/* ── AI Insights Panel ────────────────────────────────────── */}
        <GlowCard delay={0.25} glowColor="indigo" noPadding>
          <div className="p-5">
            <div className="flex items-center gap-3 mb-5">
              <AIOrb size={36} />
              <div>
                <h3 className="font-bold text-foreground">AI Recommendations</h3>
                <p className="text-xs text-muted-foreground">Personalized health actions</p>
              </div>
            </div>
            
            {recommendations && recommendations.length > 0 ? (
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
                {recommendations.map((rec, i) => (
                  <motion.div key={i} initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.4 + i * 0.1 }} className="p-4 rounded-xl bg-muted/40 border border-border flex items-start gap-3">
                    <div className="w-8 h-8 rounded-full bg-primary/10 flex items-center justify-center shrink-0 mt-0.5">
                      <Target className="w-4 h-4 text-primary" />
                    </div>
                    <p className="text-sm text-foreground leading-relaxed">{rec}</p>
                  </motion.div>
                ))}
              </div>
            ) : (
              <p className="text-sm text-muted-foreground">Keep tracking your data to receive personalized AI recommendations.</p>
            )}
          </div>
        </GlowCard>

        <ManualHealthObservationCard />
        <BodyMetricsEntryCard bodyMetrics={twinData?.bodyMetrics} />
        <HealthTrendChartCard />
        <HealthTrendsHistoryCard trends={twinData?.trends || twinData?.healthTrends || []} />
      </div>
    </PageTransition>
  );
}

function WellnessDimensionCard({ data, delay }) {
  return (
    <motion.div initial={{ opacity: 0, scale: 0.85 }} animate={{ opacity: 1, scale: 1 }} transition={{ delay, duration: 0.35 }} className="p-4 rounded-xl bg-card border border-border hover:border-primary/30 transition-all group cursor-default">
      <div className="w-10 h-10 rounded-xl flex items-center justify-center mb-3 transition-transform group-hover:scale-110" style={{ background: `${data.color}20`, border: `1px solid ${data.color}30` }}>
        <data.icon className="w-5 h-5" style={{ color: data.color }} />
      </div>
      <p className="text-xs text-muted-foreground">{data.name}</p>
      <p className="text-2xl font-bold text-foreground mt-0.5" style={{ color: data.color }}>
        {data.score}
      </p>
      <div className="h-1 bg-muted rounded-full mt-2 overflow-hidden">
        <motion.div initial={{ width: 0 }} animate={{ width: `${data.score}%` }} transition={{ duration: 1, delay: delay + 0.3 }} className="h-full rounded-full" style={{ background: data.color }} />
      </div>
    </motion.div>
  );
}

function HealthTrendChartCard() {
  const [metric, setMetric] = useState("sleep_hours");
  const [range, setRange] = useState("30d");
  const [nowMs] = useState(() => Date.now());

  const from = getRangeCutoffIso(range, nowMs);

  const { data, isLoading, isError, refetch } = useQuery({
    queryKey: ["health-trend-chart", metric, from || ""],
    queryFn: () => healthApi.getHealthTrendsPage({ metric, from, page: 0, size: 100 }),
    retry: 1,
  });

  const series = buildTrendChartSeries(data?.items || [], metric);
  const summary = summarizeTrendSeries(series);
  const meta = METRIC_META[metric] || { label: metric, unit: "" };

  return (
    <GlowCard delay={0.31} glowColor="cyan" className="lg:col-span-3">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <SectionHeader
          title={`${meta.label} Trend`}
          subtitle={meta.unit ? `Measured in ${meta.unit}` : "Measurement history"}
        />
        <div className="flex flex-wrap items-center gap-2">
          <select
            aria-label="Select chart metric"
            value={metric}
            onChange={(e) => setMetric(e.target.value)}
            className="min-h-[44px] px-3 py-2 rounded-md text-xs bg-background border border-border text-foreground"
          >
            <option value="sleep_hours">Sleep (hrs)</option>
            <option value="daily_steps">Daily Steps</option>
            <option value="water_litres">Water Intake (L)</option>
            <option value="weight_kg">Weight (kg)</option>
            <option value="height_cm">Height (cm)</option>
          </select>
          {["7d", "30d", "90d", "all"].map((r) => (
            <button
              key={r}
              type="button"
              aria-pressed={range === r}
              onClick={() => setRange(r)}
              className={`min-h-[44px] px-3 py-2 rounded-md text-xs font-medium border ${
                range === r
                  ? "bg-primary text-primary-foreground border-primary"
                  : "bg-background text-muted-foreground border-border"
              }`}
            >
              {r === "all" ? "All" : r.toUpperCase()}
            </button>
          ))}
        </div>
      </div>

      {isLoading ? (
        <div className="mt-4 space-y-3" role="status" aria-live="polite" aria-label="Loading chart data">
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
            {[0, 1, 2, 3].map((i) => (
              <div key={i} className="h-14 rounded-lg bg-muted/40 animate-pulse" />
            ))}
          </div>
          <div className="h-56 w-full rounded-lg bg-muted/40 animate-pulse" />
        </div>
      ) : isError ? (
        <div className="mt-4 flex items-center justify-between gap-3 text-sm text-destructive">
          <span>Failed to load chart data.</span>
          <button
            type="button"
            aria-label="Retry loading chart data"
            onClick={() => refetch()}
            className="min-h-[44px] px-4 py-2 rounded-md border border-border text-xs font-medium text-foreground"
          >
            Retry
          </button>
        </div>
      ) : series.length === 0 ? (
        <div className="mt-4 rounded-lg border border-border/60 bg-background/40 p-4 text-sm text-muted-foreground space-y-1">
          <p className="font-medium text-foreground">
            No {meta.label.toLowerCase()} measurements recorded for this period.
          </p>
          <p>
            Log a new measurement below or select a wider date range (such as 90d or All) to see your trend.
          </p>
        </div>
      ) : (
        <div className="mt-4 space-y-3">
          {summary && (
            <div className="space-y-2">
              <p className="text-xs text-muted-foreground">
                Based on {summary.count} {summary.count === 1 ? "measurement" : "measurements"}
                {range === "all" ? " across all recorded history" : ` in the last ${range.replace("d", " days")}`}.
              </p>
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 text-xs">
              <div className="rounded-lg border border-border/60 bg-background/40 px-3 py-2">
                <p className="text-muted-foreground">Latest</p>
                <p className="font-semibold text-foreground">{formatMetricValue(summary.latest, meta.unit)}</p>
              </div>
              <div className="rounded-lg border border-border/60 bg-background/40 px-3 py-2">
                <p className="text-muted-foreground">Period Change</p>
                <p className="font-semibold text-foreground">
                  {summary.count === 1
                    ? "First entry"
                    : `${summary.delta > 0 ? "+" : ""}${formatMetricValue(summary.delta, meta.unit)}`}
                </p>
              </div>
              <div className="rounded-lg border border-border/60 bg-background/40 px-3 py-2">
                <p className="text-muted-foreground">Lowest</p>
                <p className="font-semibold text-foreground">{formatMetricValue(summary.min, meta.unit)}</p>
              </div>
              <div className="rounded-lg border border-border/60 bg-background/40 px-3 py-2">
                <p className="text-muted-foreground">Highest</p>
                <p className="font-semibold text-foreground">{formatMetricValue(summary.max, meta.unit)}</p>
              </div>
              </div>
            </div>
          )}
          <div className="w-full h-56" role="img" aria-label={`${meta.label} trend chart`}>
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={series}>
                <CartesianGrid strokeDasharray="3 3" stroke="hsl(var(--border))" />
                <XAxis dataKey="dateLabel" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} />
                <Tooltip
                  formatter={(val) => [formatMetricValue(Number(val), meta.unit), meta.label]}
                  contentStyle={{
                    background: "hsl(var(--card))",
                    border: "1px solid hsl(var(--border))",
                    borderRadius: "8px",
                    fontSize: "12px",
                  }}
                />
                <Area
                  type="monotone"
                  dataKey="value"
                  stroke="#06b6d4"
                  fill="#06b6d4"
                  fillOpacity={0.2}
                />
              </AreaChart>
            </ResponsiveContainer>
          </div>
          <details className="text-xs text-muted-foreground">
            <summary className="cursor-pointer font-medium text-foreground">
              View data table ({series.length} points)
            </summary>
            <div className="mt-2 overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-border">
                    <th className="py-1 pr-3">Date</th>
                    <th className="py-1">{meta.label}{meta.unit ? ` (${meta.unit})` : ""}</th>
                  </tr>
                </thead>
                <tbody>
                  {series.map((pt, idx) => (
                    <tr key={`${pt.recordedAt}-${idx}`} className="border-b border-border/50">
                      <td className="py-1 pr-3">{pt.dateLabel}</td>
                      <td className="py-1 font-medium text-foreground">{formatMetricValue(pt.value, meta.unit)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </details>
        </div>
      )}
    </GlowCard>
  );
}

function ManualHealthObservationCard() {
  const queryClient = useQueryClient();
  const [avgHoursPerNight, setAvgHoursPerNight] = useState("");
  const [stepsPerDay, setStepsPerDay] = useState("");
  const [dailyCalories, setDailyCalories] = useState("");
  const [waterLitres, setWaterLitres] = useState("");
  const [feedback, setFeedback] = useState({ type: "", message: "" });

  const mutation = useMutation({
    mutationFn: (payload) => healthApi.updateHealthData(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["health-twin"] });
      queryClient.invalidateQueries({ queryKey: ["health-data"] });
      queryClient.invalidateQueries({ queryKey: ["health-trends"] });
      queryClient.invalidateQueries({ queryKey: ["health-trend-chart"] });
      setFeedback({ type: "success", message: "Health observations updated." });
    },
    onError: (err) => {
      const msg = err?.response?.data?.message || "Failed to update health observations.";
      setFeedback({ type: "error", message: msg });
    },
  });

  const handleSubmit = (e) => {
    e.preventDefault();
    setFeedback({ type: "", message: "" });

    const payload = {};
    if (avgHoursPerNight !== "") {
      payload.sleepData = { avgHoursPerNight: Number(avgHoursPerNight) };
    }
    if (stepsPerDay !== "") {
      payload.activityData = { stepsPerDay: Number(stepsPerDay) };
    }
    if (dailyCalories !== "" || waterLitres !== "") {
      payload.nutritionData = {};
      if (dailyCalories !== "") payload.nutritionData.dailyCalories = Number(dailyCalories);
      if (waterLitres !== "") payload.nutritionData.waterLitres = Number(waterLitres);
    }

    if (Object.keys(payload).length === 0) {
      setFeedback({ type: "error", message: "Enter at least one health observation." });
      return;
    }

    mutation.mutate(payload);
  };

  return (
    <GlowCard delay={0.28} glowColor="emerald" className="lg:col-span-3">
      <SectionHeader title="Log Health Observations" subtitle="Manual sleep, activity, and nutrition entry" />
      <form onSubmit={handleSubmit} className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mt-4">
        <div>
          <label htmlFor="obs-sleep" className="block text-xs font-medium text-muted-foreground mb-1">
            Sleep (hours/night)
          </label>
          <input
            id="obs-sleep"
            type="number"
            inputMode="decimal"
            step="0.5"
            min="0"
            max="24"
            value={avgHoursPerNight}
            onChange={(e) => setAvgHoursPerNight(e.target.value)}
            placeholder="e.g. 7.5"
            className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-background border border-border text-sm text-foreground"
          />
        </div>
        <div>
          <label htmlFor="obs-steps" className="block text-xs font-medium text-muted-foreground mb-1">
            Daily Steps
          </label>
          <input
            id="obs-steps"
            type="number"
            inputMode="numeric"
            min="0"
            value={stepsPerDay}
            onChange={(e) => setStepsPerDay(e.target.value)}
            placeholder="e.g. 8500"
            className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-background border border-border text-sm text-foreground"
          />
        </div>
        <div>
          <label htmlFor="obs-calories" className="block text-xs font-medium text-muted-foreground mb-1">
            Daily Calories (kcal)
          </label>
          <input
            id="obs-calories"
            type="number"
            inputMode="numeric"
            min="0"
            value={dailyCalories}
            onChange={(e) => setDailyCalories(e.target.value)}
            placeholder="e.g. 2100"
            className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-background border border-border text-sm text-foreground"
          />
        </div>
        <div>
          <label htmlFor="obs-water" className="block text-xs font-medium text-muted-foreground mb-1">
            Water Intake (litres)
          </label>
          <input
            id="obs-water"
            type="number"
            inputMode="decimal"
            step="0.1"
            min="0"
            value={waterLitres}
            onChange={(e) => setWaterLitres(e.target.value)}
            placeholder="e.g. 2.5"
            className="w-full min-h-[44px] px-3 py-2 rounded-lg bg-background border border-border text-sm text-foreground"
          />
        </div>
        <div className="sm:col-span-2 lg:col-span-4 flex flex-wrap items-center gap-3">
          <button
            type="submit"
            disabled={mutation.isPending}
            className="min-h-[44px] px-4 py-2 rounded-lg bg-primary text-primary-foreground text-sm font-medium disabled:opacity-50"
          >
            {mutation.isPending ? "Saving..." : "Save Observations"}
          </button>
          {feedback.message && (
            <span
              role="status"
              className={`text-xs font-medium ${
                feedback.type === "error" ? "text-destructive" : "text-emerald-500"
              }`}
            >
              {feedback.message}
            </span>
          )}
        </div>
      </form>
    </GlowCard>
  );
}

function HealthTrendsHistoryCard({ trends }) {
  const [range, setRange] = useState("all");
  const [metricFilter, setMetricFilter] = useState("all");
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [showFilters, setShowFilters] = useState(false);
  const [page, setPage] = useState(0);
  const [nowMs] = useState(() => Date.now());
  const pageSize = 10;

  const rangeDays = range === "7d" ? 7 : range === "30d" ? 30 : range === "90d" ? 90 : null;
  const isInvalidDateRange = Boolean(startDate && endDate && startDate > endDate);
  const computedFrom = startDate
    ? `${startDate}T00:00:00`
    : rangeDays != null
    ? new Date(nowMs - rangeDays * 24 * 60 * 60 * 1000).toISOString().slice(0, 19)
    : undefined;
  const computedTo = endDate ? `${endDate}T23:59:59.999999999` : undefined;

  const {
    data: serverTrendsPage,
    isLoading,
    isError,
    refetch,
  } = useQuery({
    queryKey: ["health-trends", metricFilter, computedFrom || "", computedTo || "", page, pageSize],
    queryFn: () =>
      healthApi.getHealthTrendsPage({
        metric: metricFilter,
        from: computedFrom,
        to: computedTo,
        page,
        size: pageSize,
      }),
    enabled: !isInvalidDateRange,
    retry: 1,
  });

  const items = Array.isArray(serverTrendsPage?.items) ? serverTrendsPage.items : [];
  const totalCount = serverTrendsPage?.totalCount ?? null;
  const hasNext = totalCount != null ? (page + 1) * pageSize < totalCount : items.length === pageSize;

  const handleResetFilters = () => {
    setRange("all");
    setMetricFilter("all");
    setStartDate("");
    setEndDate("");
    setPage(0);
  };

  return (
    <GlowCard delay={0.32} glowColor="indigo" className="lg:col-span-3">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <SectionHeader title="Measurement History" subtitle="Recent recorded health observation changes" />
        <div className="flex flex-wrap items-center gap-2">
          {["7d", "30d", "90d", "all"].map((r) => (
            <button
              key={r}
              type="button"
              aria-pressed={range === r && !startDate && !endDate}
              onClick={() => {
                setRange(r);
                setStartDate("");
                setEndDate("");
                setPage(0);
              }}
              className={`min-h-[44px] px-3 py-2 rounded-md text-xs font-medium border ${
                range === r && !startDate && !endDate
                  ? "bg-primary text-primary-foreground border-primary"
                  : "bg-background text-muted-foreground border-border"
              }`}
            >
              {r === "all" ? "All" : r.toUpperCase()}
            </button>
          ))}
          <button
            type="button"
            aria-expanded={showFilters}
            aria-controls="history-advanced-filters"
            onClick={() => setShowFilters((v) => !v)}
            className="min-h-[44px] px-3 py-2 rounded-md text-xs font-medium border border-border bg-background text-foreground"
          >
            {showFilters ? "Hide Filters" : "Filters"}
            {(metricFilter !== "all" || startDate || endDate) && " •"}
          </button>
        </div>
      </div>
      {showFilters && (
        <div id="history-advanced-filters" className="mt-3 pt-3 border-t border-border flex flex-wrap items-center gap-2">
          <select
            aria-label="Filter by metric"
            value={metricFilter}
            onChange={(e) => {
              setMetricFilter(e.target.value);
              setPage(0);
            }}
            className="min-h-[44px] px-2.5 py-2 rounded-md text-xs bg-background border border-border text-foreground"
          >
            <option value="all">All metrics</option>
            <option value="sleep_hours">Sleep</option>
            <option value="daily_steps">Steps</option>
            <option value="water_litres">Water</option>
            <option value="weight_kg">Weight</option>
            <option value="height_cm">Height</option>
          </select>
          <input
            type="date"
            aria-label="Start date"
            value={startDate}
            onChange={(e) => {
              setStartDate(e.target.value);
              setPage(0);
            }}
            className="min-h-[44px] px-2.5 py-2 rounded-md text-xs bg-background border border-border text-foreground"
          />
          <input
            type="date"
            aria-label="End date"
            value={endDate}
            onChange={(e) => {
              setEndDate(e.target.value);
              setPage(0);
            }}
            className="min-h-[44px] px-2.5 py-2 rounded-md text-xs bg-background border border-border text-foreground"
          />
          <button
            type="button"
            onClick={handleResetFilters}
            className="min-h-[44px] px-3 py-2 rounded-md text-xs font-medium border border-border text-muted-foreground hover:text-foreground"
          >
            Reset
          </button>
        </div>
      )}
      {isInvalidDateRange ? (
        <p role="alert" className="text-sm text-destructive mt-4">
          Start date must not be after end date.
        </p>
      ) : isLoading ? (
        <div className="mt-4 flex items-center gap-2 text-sm text-muted-foreground">
          <Loader2 className="w-4 h-4 animate-spin" />
          <span>Loading measurement history...</span>
        </div>
      ) : isError ? (
        <div className="mt-4 flex items-center justify-between gap-3 text-sm text-destructive">
          <span>Failed to load measurement history.</span>
          <button
            type="button"
            aria-label="Retry loading measurement history"
            onClick={() => refetch()}
            className="min-h-[44px] px-4 py-2 rounded-md border border-border text-xs font-medium text-foreground"
          >
            Retry
          </button>
        </div>
      ) : items.length === 0 ? (
        <>
          <p className="text-sm text-muted-foreground mt-4">
            No measurement history matches the selected filter.
          </p>
          {page > 0 && (
            <div className="mt-4 flex items-center justify-between text-xs text-muted-foreground">
              <button
                type="button"
                aria-label="Previous page of measurement history"
                onClick={() => setPage((p) => Math.max(0, p - 1))}
                className="min-h-[44px] px-3 py-2 rounded-md border border-border"
              >
                Previous
              </button>
              <span>
              Page {page + 1}
              {totalCount != null ? ` (${totalCount} total)` : ""}
            </span>
              <button
                type="button"
                aria-label="Next page of measurement history"
                disabled
                className="min-h-[44px] px-3 py-2 rounded-md border border-border disabled:opacity-40"
              >
                Next
              </button>
            </div>
          )}
        </>
      ) : (
        <>
          <div className="mt-4 divide-y divide-border">
            {items.map((t, idx) => (
              <div key={`${t.metric}-${t.recordedAt || idx}`} className="py-2.5 flex items-center justify-between text-sm">
                <div className="flex items-center gap-2">
                  <span className="font-medium text-foreground capitalize">
                    {(t.metric || "").replace(/_/g, " ")}
                  </span>
                  <span className="text-xs px-2 py-0.5 rounded-full bg-muted text-muted-foreground">
                    {t.direction === "INITIAL" ? "Initial" : t.direction || "STABLE"}
                  </span>
                  {t.source && (
                    <span className="text-[11px] px-2 py-0.5 rounded-full bg-primary/10 text-primary">
                      {t.source}
                    </span>
                  )}
                </div>
                <div className="text-right">
                  <span className="font-semibold text-foreground">
                    {t.previousValue != null ? `${t.previousValue} -> ${t.currentValue}` : `Initial: ${t.currentValue}`}
                  </span>
                  {t.recordedAt && (
                    <p className="text-[11px] text-muted-foreground">
                      {new Date(t.recordedAt).toLocaleString()}
                    </p>
                  )}
                </div>
              </div>
            ))}
          </div>
          <div className="mt-4 flex items-center justify-between text-xs text-muted-foreground">
            <button
              type="button"
              aria-label="Previous page of measurement history"
              disabled={page === 0}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="min-h-[44px] px-3 py-2 rounded-md border border-border disabled:opacity-40"
            >
              Previous
            </button>
            <span>
              Page {page + 1}
              {totalCount != null ? ` (${totalCount} total)` : ""}
            </span>
            <button
              type="button"
              aria-label="Next page of measurement history"
              disabled={!hasNext}
              onClick={() => setPage((p) => p + 1)}
              className="min-h-[44px] px-3 py-2 rounded-md border border-border disabled:opacity-40"
            >
              Next
            </button>
          </div>
        </>
      )}
    </GlowCard>
  );
}

function BodyMetricsEntryCard({ bodyMetrics }) {
  const queryClient = useQueryClient();
  const [unitSystem, setUnitSystem] = useState("metric");
  const [weightKg, setWeightKg] = useState("");
  const [heightCm, setHeightCm] = useState("");
  const [canonicalWeightKg, setCanonicalWeightKg] = useState(null);
  const [canonicalHeightCm, setCanonicalHeightCm] = useState(null);
  const [feedback, setFeedback] = useState({ type: "", message: "" });

  const handleUnitChange = (nextUnit) => {
    if (nextUnit === unitSystem) return;
    if (weightKg !== "") {
      const parsed = Number(weightKg);
      if (!Number.isNaN(parsed)) {
        const baseKg = canonicalWeightKg != null
          ? canonicalWeightKg
          : unitSystem === "imperial"
          ? lbsToKg(parsed)
          : parsed;
        setCanonicalWeightKg(baseKg);
        setWeightKg(String(nextUnit === "imperial" ? kgToLbs(baseKg) : baseKg));
      }
    }
    if (heightCm !== "") {
      const parsed = Number(heightCm);
      if (!Number.isNaN(parsed)) {
        const baseCm = canonicalHeightCm != null
          ? canonicalHeightCm
          : unitSystem === "imperial"
          ? inchesToCm(parsed)
          : parsed;
        setCanonicalHeightCm(baseCm);
        setHeightCm(String(nextUnit === "imperial" ? cmToInches(baseCm) : baseCm));
      }
    }
    setUnitSystem(nextUnit);
  };

  const mutation = useMutation({
    mutationFn: (payload) => healthApi.updateHealthData(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["health-twin"] });
      queryClient.invalidateQueries({ queryKey: ["health-data"] });
      queryClient.invalidateQueries({ queryKey: ["health-trends"] });
      queryClient.invalidateQueries({ queryKey: ["health-trend-chart"] });
      setFeedback({ type: "success", message: "Body metrics saved." });
    },
    onError: (err) => {
      setFeedback({
        type: "error",
        message: err?.response?.data?.message || "Failed to save body metrics.",
      });
    },
  });

  const handleSubmit = (e) => {
    e.preventDefault();
    setFeedback({ type: "", message: "" });
    const body = {};
    if (weightKg !== "") {
      const rawW = Number(weightKg);
      const w = canonicalWeightKg != null ? canonicalWeightKg : unitSystem === "imperial" ? lbsToKg(rawW) : rawW;
      if (Number.isNaN(w) || w <= 0 || w > 500) {
        setFeedback({
          type: "error",
          message:
            unitSystem === "imperial"
              ? "Weight must be between 0 and 1102.3 lbs."
              : "Weight must be between 0 and 500 kg.",
        });
        return;
      }
      body.weightKg = w;
    }
    if (heightCm !== "") {
      const rawH = Number(heightCm);
      const h = canonicalHeightCm != null ? canonicalHeightCm : unitSystem === "imperial" ? inchesToCm(rawH) : rawH;
      if (Number.isNaN(h) || h <= 0 || h > 300) {
        setFeedback({
          type: "error",
          message:
            unitSystem === "imperial"
              ? "Height must be between 0 and 118.1 in."
              : "Height must be between 0 and 300 cm.",
        });
        return;
      }
      body.heightCm = h;
    }
    if (Object.keys(body).length === 0) {
      setFeedback({ type: "error", message: "Enter weight or height." });
      return;
    }
    mutation.mutate({ bodyMetrics: body });
  };

  return (
    <GlowCard delay={0.3} glowColor="cyan" className="lg:col-span-3">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <SectionHeader
          title="Body Metrics & BMI"
          subtitle={
            bodyMetrics?.bmi != null
              ? `Current BMI: ${bodyMetrics.bmi}`
              : "Enter both weight and height to calculate BMI"
          }
        />
        <div className="flex items-center gap-1.5">
          {["metric", "imperial"].map((u) => (
            <button
              key={u}
              type="button"
              aria-pressed={unitSystem === u}
              onClick={() => handleUnitChange(u)}
              className={`min-h-[44px] px-3 py-2 rounded-md text-xs font-medium border ${
                unitSystem === u
                  ? "bg-primary text-primary-foreground border-primary"
                  : "bg-background text-muted-foreground border-border"
              }`}
            >
              {u === "metric" ? "kg / cm" : "lbs / in"}
            </button>
          ))}
        </div>
      </div>
      <form onSubmit={handleSubmit} className="grid grid-cols-1 sm:grid-cols-2 gap-4 mt-4">
        <div>
          <label htmlFor="obs-weight" className="block text-xs font-medium text-muted-foreground mb-1">
            Weight ({unitSystem === "metric" ? "kg" : "lbs"})
          </label>
          <input
            id="obs-weight"
            type="number"
            inputMode="decimal"
            step="0.1"
            value={weightKg}
            onChange={(e) => {
              setWeightKg(e.target.value);
              setCanonicalWeightKg(null);
            }}
            placeholder={
              bodyMetrics?.weightKg != null
                ? String(unitSystem === "metric" ? bodyMetrics.weightKg : kgToLbs(bodyMetrics.weightKg))
                : unitSystem === "metric"
                ? "e.g. 70.5"
                : "e.g. 155"
            }
            className="w-full px-3 py-2 rounded-lg bg-background border border-border text-sm text-foreground"
          />
        </div>
        <div>
          <label htmlFor="obs-height" className="block text-xs font-medium text-muted-foreground mb-1">
            Height ({unitSystem === "metric" ? "cm" : "in"})
          </label>
          <input
            id="obs-height"
            type="number"
            inputMode="decimal"
            step="0.1"
            value={heightCm}
            onChange={(e) => {
              setHeightCm(e.target.value);
              setCanonicalHeightCm(null);
            }}
            placeholder={
              bodyMetrics?.heightCm != null
                ? String(unitSystem === "metric" ? bodyMetrics.heightCm : cmToInches(bodyMetrics.heightCm))
                : unitSystem === "metric"
                ? "e.g. 175"
                : "e.g. 69"
            }
            className="w-full px-3 py-2 rounded-lg bg-background border border-border text-sm text-foreground"
          />
        </div>
        <div className="sm:col-span-2 flex flex-wrap items-center gap-3">
          <button
            type="submit"
            disabled={mutation.isPending}
            className="min-h-[44px] px-4 py-2 rounded-lg bg-primary text-primary-foreground text-sm font-medium disabled:opacity-50"
          >
            {mutation.isPending ? "Saving..." : "Save Body Metrics"}
          </button>
          {feedback.message && (
            <span
              role="status"
              className={`text-xs font-medium ${
                feedback.type === "error" ? "text-destructive" : "text-emerald-500"
              }`}
            >
              {feedback.message}
            </span>
          )}
        </div>
      </form>
    </GlowCard>
  );
}
