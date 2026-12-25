import { ApiError } from "./api/client";

/** What the panel says for each refusal code of the API. */
const messages: Record<string, string> = {
  offline: "The server cannot be reached. Check your connection and try again.",
  unauthorized: "Your session has ended. Sign in again.",
  not_on_team: "This Google account is not on the team. Ask an owner to invite you.",
  invalid_google_token: "Google could not confirm the account. Try again.",
  google_sign_in_off: "Google sign-in is not set up on this server yet.",
  wrong_code: "That code is not right. Check the authenticator app and try again.",
  too_many_wrong_codes: "Too many wrong codes. Wait 15 minutes, then try again.",
  two_step_required: "Enter your two-step code first.",
  two_step_already_set: "Two-step verification is already set up for this account.",
  two_step_not_set_up: "Set up two-step verification first.",
  not_allowed: "Your role does not allow this.",
  reason_required: "Write a short reason, at least three letters.",
  member_exists: "Someone with this e-mail is already on the team.",
  member_not_found: "This member is no longer on the team.",
  invalid_member: "Check the name, the e-mail and the role.",
  last_owner: "The team needs at least one owner.",
  cannot_remove_self: "You cannot remove yourself. Ask another owner.",
  source_not_found: "This source no longer exists.",
  source_in_use: "Questions cite this source, so it cannot be removed.",
  invalid_source: "Check the title and the link. A link must start with https://.",
  level_not_found: "This level no longer exists.",
  invalid_level: "Check the titles, the description, the difficulty and the topic.",
  invalid_comment: "A comment needs a name and a text.",
  comment_not_found: "This comment is no longer there.",
  level_already_live: "This level is already live.",
  not_enough_questions: "The level does not have enough approved questions yet.",
  not_enough_comments: "The level needs at least five level-up comments.",
  earlier_level_not_live: "Levels open in order. Publish the earlier levels first.",
  question_not_found: "This question no longer exists.",
  invalid_question: "Check the question. A text is too long, or something is missing.",
  question_incomplete: "The question is not finished yet.",
  question_retired: "This question is retired. Restore it first.",
  not_a_draft: "Only a draft can be sent to review.",
  not_in_review: "This question is not in review any more.",
  not_retired: "This question is not retired.",
  own_question: "You wrote this version, so someone else has to approve it.",
  already_approved_by_you: "You gave the first approval. A second reviewer has to give the other one.",
  note_required: "Write a note for the editor before you send it back.",
  office_not_found: "This office no longer exists.",
  office_exists: "An office with this English name is already in the directory.",
  invalid_office: "Check the office. Both names are needed, and a link must start with https://.",
  invalid_import_file: "This file cannot be used. Start from the template.",
  import_not_found: "This file is no longer waiting. Upload it again.",
  nothing_to_import: "No row of this file passed the checks, so there is nothing to import.",
  import_stale: "A level, source or office changed since the upload. Upload the file again.",
  body_too_large: "The file is too large. Keep it under 1 MB, or split it into smaller files.",
  ai_unavailable: "The AI draft tool is switched off on this server.",
  invalid_ai_request: "Check the settings. Pick a source, a level, at least one type and 1 to 20 questions.",
  source_has_no_text: "This source has no text yet. Paste the text of the law or page into it in the Sources library.",
  ai_draft_running: "Drafts are already being written. Wait until they arrive.",
  draft_not_found: "This draft is no longer there.",
  nothing_kept: "Keep at least one draft first.",
  draft_incomplete: "A kept draft is not finished yet. Edit it or discard it.",
  no_open_reports: "This question has no open reports left. Someone else may have closed them.",
  player_not_flagged: "This player has no flag. Someone else may have cleared it.",
  player_already_hidden: "This player is already hidden from the boards this week.",
  player_not_hidden: "This player is not hidden from the boards.",
  announcement_not_found: "This announcement is no longer there. Someone else may have removed it.",
  announcement_already_sent: "Players already have this announcement, so it cannot be changed. It can only be taken back.",
  invalid_announcement: "Write a title of up to 80 letters and a message of up to 2,000.",
  event_not_found: "This event is no longer there.",
  event_exists: "This day already has an event in that year. Open it from the list instead.",
  event_day_taken: "Another event ends on the same day. The app shows one event at a time.",
  invalid_media: "This picture cannot be used.",
  invalid_splash: "Upload a picture and pick a colour before turning the opening screen on.",
  invalid_event: "Fill in every text, pick a limited badge and a picture, and make sure the event does not end before it starts.",
  push_not_found: "This push is no longer there. Refresh the page.",
  push_already_sent: "This push already went out, so it can no longer be cancelled.",
  push_not_ready: "The server has no push service yet. A test can go out once Firebase is connected.",
  push_no_device: "No phone is known for you. Sign in to the app with the same e-mail as here and allow notifications.",
  invalid_push: "A push needs a title of up to 65 characters, an audience and a screen to open.",
  daily_day_locked: "Players already have the challenge of this day, so it can no longer be changed.",
  invalid_daily_plan: "A day takes up to five different approved questions, and only a day from today on can be planned.",
  class_not_found: "This class is no longer there.",
  class_not_reported: "This class has no open reports. Someone else may have closed them.",
  invalid_message: "Write a title of up to 80 letters and a message of up to 1,000.",
  player_not_found: "This player is no longer there.",
  player_already_suspended: "This player is already suspended.",
  player_not_suspended: "This player is not suspended.",
  player_has_no_photo: "This player shows a drawn picture already.",
  player_not_reported: "The reports about this player are closed already.",
  shields_full: "This player already holds five shields, which is the most.",
  invalid_parameter: "Something in the request was not understood.",
};

/** The names the settings page uses for the fields the API can refuse. */
const settingsFields: Record<string, string> = {
  "versions.latest_name": "the latest version name",
  "versions.latest_code": "the latest version code",
  "versions.min_code": "the minimum allowed version",
  "versions.suggest_code": "the suggested version",
  "maintenance.message_bn": "the maintenance message",
  "maintenance.message_en": "the English maintenance message",
  "game.reminder_hour": "the default reminder time",
  "game.streak_warning_hour": "the time of the streak warning",
  "game.free_shields_per_week": "the free streak shields",
  "game.report_reward_coins": "the report reward (0 to 1,000 coins)",
  "map.per_million": "the first light per million people (at least 1)",
  "map.least": "the least answers for the first light (at least 1)",
  "map.step": "how much harder each next light is (2 to 10 times)",
  "sky.storm_wind": "the wind of a storm (1 to 60 m/s)",
  "sky.windy": "the wind of a windy sky (1 to 60 m/s)",
  "sky.heat": "the heat wave (20 to 60 °C)",
  "sky.cold": "the cold wave (−10 to 25 °C, and below the heat wave)",
  "links.privacy_url": "the privacy policy link",
  "links.delete_url": "the delete account link",
  "links.support_email": "the support e-mail",
};

/** "Check the minimum allowed version.", for a setting by the name the API gives it. */
export function checkSetting(field: string): string {
  return `Check ${settingsFields[field] ?? "the settings"}.`;
}

export function errorMessage(error: unknown): string {
  if (!(error instanceof ApiError)) return "Something went wrong. Try again.";
  if (error.code === "invalid_settings") {
    return checkSetting(error.detail);
  }
  // For these the API says in a sentence what to fix.
  if ((error.code === "question_incomplete" || error.code === "invalid_question" || error.code === "invalid_import_file" || error.code === "invalid_media" || error.code === "draft_incomplete") && error.detail) {
    return error.detail;
  }
  return messages[error.code] ?? "Something went wrong on the server. Try again.";
}
