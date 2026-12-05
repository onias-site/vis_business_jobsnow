package com.vis.business.bots.skill.save;

import com.ccp.process.CcpProcessStatus;

/**
 * Diversions of the {@code saveSkill} command, mapped in the {@code stepFlow} of its steps, each one with the reply the
 * step left in {@code botReply}: {@code invalidSkill} ends the session, {@code invalidSynonyms} asks for the synonyms
 * again.
 */
public enum VisSupportSaveSkillStatus implements CcpProcessStatus {
	/** Status 400: the skill typed with the command does not have from 2 to 50 characters, or is a synonym of another skill. */
	invalidSkill(400),
	/** Status 422: a synonym does not have from 2 to 50 characters, or is already known as a skill or as a synonym of one. */
	invalidSynonyms(422),
	;

	/** The HTTP status code. */
	public final int status;

	/**
	 * Associates the HTTP status code.
	 * @param status the HTTP status code
	 */
	private VisSupportSaveSkillStatus(int status) {
		this.status = status;
	}

	/**
	 * Returns the HTTP status code.
	 * @return the status code
	 */
	public int asNumber() {
		return this.status;
	}
}
