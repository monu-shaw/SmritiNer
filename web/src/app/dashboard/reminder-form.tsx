"use client";

import { useActionState } from "react";
import { reminderCategories } from "./reminder-categories";
import { saveReminder } from "./actions";

type ReminderDraft = {
  id: string;
  title: string;
  voice_text: string;
  category: string;
  time_hhmm: string;
  locale: string;
  is_active: boolean;
  days_of_week: number[];
};

const days = [
  { value: 1, label: "Mon" },
  { value: 2, label: "Tue" },
  { value: 3, label: "Wed" },
  { value: 4, label: "Thu" },
  { value: 5, label: "Fri" },
  { value: 6, label: "Sat" },
  { value: 7, label: "Sun" },
];

export function ReminderForm({ patientId, reminder }: { patientId: string; reminder?: ReminderDraft }) {
  const time = reminder?.time_hhmm.slice(0, 5) ?? "08:00";
  const selectedDays = reminder?.days_of_week.length ? reminder.days_of_week : days.map((day) => day.value);
  const [state, action, busy] = useActionState(saveReminder, { message: "", ok: false });
  return (
    <form action={action} className="reminder-form" aria-busy={busy}>
      <input type="hidden" name="id" value={reminder?.id ?? ""} />
      <input type="hidden" name="patientId" value={patientId} />
      <label>Reminder title<input name="title" required maxLength={120} defaultValue={reminder?.title ?? ""} placeholder="For example, morning medicine" /></label>
      <label>Time<input name="localTime" type="time" required defaultValue={time} /></label>
      <label>Category
        <select name="category" defaultValue={reminder?.category ?? "MEDICINE"}>
          {Object.entries(reminderCategories).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
      </label>
      <label>Prompt language
        <select name="locale" defaultValue={reminder?.locale ?? "en"}>
          <option value="as">Assamese</option><option value="mni">Manipuri</option><option value="kha">Khasi</option>
          <option value="lus">Mizo</option><option value="bn">Bengali</option><option value="hi">Hindi</option><option value="en">English</option>
        </select>
      </label>
      <label className="form-wide">Spoken reminder text<textarea name="details" rows={2} maxLength={500} defaultValue={reminder?.voice_text ?? ""} placeholder="Time to take your morning medicine with warm water" /></label>
      <fieldset className="form-wide reminder-days"><legend>Repeat on</legend>{days.map((day) => <label key={day.value}><input type="checkbox" name="daysOfWeek" value={day.value} defaultChecked={selectedDays.includes(day.value)} />{day.label}</label>)}</fieldset>
      <label className="toggle-row"><input type="checkbox" name="active" defaultChecked={reminder?.is_active ?? true} /> Active reminder</label>
      {state.message && <p role={state.ok ? "status" : "alert"} className={state.ok ? "form-success form-wide" : "form-error form-wide"}>{state.message}</p>}
      <button className="button button-primary" type="submit" disabled={busy}>{busy ? "Saving…" : reminder ? "Save changes" : "Add reminder"}</button>
    </form>
  );
}
