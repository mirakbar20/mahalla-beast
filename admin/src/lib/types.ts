export type Language = "ru" | "uz" | "en";

export interface LocalizedText {
  ru?: string;
  uz?: string;
  en?: string;
}

export interface AdminCounts {
  profiles: number;
  districts: number;
  beasts: number;
  pending_submissions: number;
  open_reports: number;
  active_events: number;
  active_tasks: number;
}

export interface PendingSubmissionOverview {
  id: string;
  user_id: string;
  user_name: string | null;
  task_title: LocalizedText | null;
  verification_type: string;
  proof_url: string | null;
  created_at: string;
}

export interface RecentReport {
  id: string;
  reporter_id: string;
  reporter_name: string | null;
  target_type: string;
  target_id: string;
  reason: string;
  details: string | null;
  status: string;
  created_at: string;
}

export interface TopDistrict {
  id: string;
  title: string;
  members: number;
  level: number;
  total_xp: number;
  has_beast: boolean;
}

export interface AdminOverview {
  counts: AdminCounts;
  recent_reports: RecentReport[];
  pending_submissions: PendingSubmissionOverview[];
  top_districts: TopDistrict[];
  generated_at: string;
}

export interface TaskRow {
  id: string;
  code: string;
  category: string;
  scope: string;
  title: LocalizedText;
  description: LocalizedText;
  instructions: LocalizedText;
  verification_type: string;
  target_value: number;
  unit: string | null;
  xp_reward: number;
  coin_reward: number;
  icon_key: string | null;
  min_level: number;
  is_active: boolean;
  starts_at: string | null;
  ends_at: string | null;
}

export type AchievementCondition =
  | { type: "beast_exists" }
  | { type: "xp" | "members" | "beast_level" | "tasks"; value: number };

export interface AchievementRow {
  id: string;
  code: string;
  title: LocalizedText;
  description: LocalizedText;
  condition: AchievementCondition;
  is_active: boolean;
}

export interface TaskGiftRow {
  task_id: string;
  item_id: string;
}

export interface SuspectRow {
  user_id: string;
  name: string | null;
  mahalla: string | null;
  signals: Array<{ code: string; amount: number }>;
  last_at: string;
}

export interface EventRow {
  id: string;
  code: string;
  type: string;
  title: LocalizedText;
  description: LocalizedText;
  starts_at: string;
  ends_at: string;
  goal_type: string;
  goal_target: number;
  reward: { xp?: number; coins?: number } | null;
  is_active: boolean;
  guest_allowed: boolean;
}

export interface CatalogItemRow {
  id: string;
  code: string;
  category: string;
  rarity: string;
  name: LocalizedText;
  description: LocalizedText;
  currency: string;
  price: number;
  preview_key: string | null;
  is_active: boolean;
}

export interface DistrictRow {
  id: string;
  city_id: string;
  slug: string;
  names: LocalizedText;
  description: LocalizedText;
  egg_threshold: number;
  level: number;
  total_xp: number;
  is_active: boolean;
  /** The resident who added a mahalla that was missing from the list. */
  created_by: string | null;
}

export interface RegionRow {
  id: string;
  names: LocalizedText;
}

export interface CityRow {
  id: string;
  region_id: string | null;
  kind: "city" | "district";
  names: LocalizedText;
}

export interface ProfileLite {
  id: string;
  username: string | null;
  display_name: string | null;
}

export interface SubmissionRow {
  id: string;
  user_id: string;
  task_id: string;
  verification_type: string;
  proof_url: string | null;
  created_at: string;
}

export interface ReportRow {
  id: string;
  reporter_id: string;
  target_type: string;
  target_id: string;
  reason: string;
  details: string | null;
  created_at: string;
}

export interface UserRow {
  id: string;
  username: string | null;
  display_name: string | null;
  role: string;
  district_id: string | null;
  is_profile_public: boolean;
  created_at: string;
}

export interface SpeciesRow {
  id: string;
  code: string;
  names: LocalizedText;
  descriptions: LocalizedText;
  rarity: string;
  palette: { primary?: string; secondary?: string; accent?: string; glow?: string } | null;
  traits: { horn?: string; ears?: string; tail?: string; pattern?: string; eyes?: string } | null;
  is_active: boolean;
}
