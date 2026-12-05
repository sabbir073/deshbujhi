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
  "links.privacy_url": "the privacy policy link",
  "links.delete_url": "the delete account link",
  "links.support_email": "the support e-mail",
};

export function errorMessage(error: unknown): string {
  if (!(error instanceof ApiError)) return "Something went wrong. Try again.";
  if (error.code === "invalid_settings") {
    return `Check ${settingsFields[error.detail] ?? "the settings"}.`;
  }
  return messages[error.code] ?? "Something went wrong on the server. Try again.";
}
