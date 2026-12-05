package com.vis.business.bots.skill.parent;

import com.ccp.process.CcpProcessStatus;

/**
 * Diversions of the {@code changeSkillHierarchy} command, mapped in the {@code stepFlow} of its steps, each one with the
 * reply the step left in {@code botReply}: {@code invalidCommand} ends the session, {@code invalidSkills} asks for the
 * skills again.
 */
public enum VisSupportChangeSkillHierarchyStatus implements CcpProcessStatus {
	/** Status 400: the type is neither {@code add} nor {@code remove}, or the implicit knowledge does not have from 2 to 50 characters. */
	invalidCommand(400),
	/**
	 * Status 422: a skill does not have from 2 to 50 characters, is the implicit knowledge itself, is a synonym of another
	 * skill or, in a dissociation, has no record.
	 */
	invalidSkills(422),
	;

	/** The HTTP status code. */
	public final int status;

	/**
	 * Associates the HTTP status code.
	 * @param status the HTTP status code
	 */
	private VisSupportChangeSkillHierarchyStatus(int status) {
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
