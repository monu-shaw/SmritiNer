export const reminderCategories = {
  MEDICINE: "Medicine",
  HYDRATION: "Hydration",
  DAILY_ACTIVITY: "Daily activity",
  APPOINTMENT: "Appointment",
};

export function reminderCategoryLabel(category: string) {
  return reminderCategories[category as keyof typeof reminderCategories] ?? category;
}
