package com.ascend.entity;

/** A Monarch's current form (2.19): 0 normal, 1 Awakened, 2 Final Form. Synced to clients so the body can change. */
public interface MonarchForm {
	int form();

	void setForm(int form);
}
