package com.vis.business.resume;

import com.ccp.decorators.CcpJsonRepresentation;
import com.vis.entities.VisEntityAllowLinkedinViewing;

/**
 * What the user does with the viewing of their LinkedIn address in the rankings of the resumes (the checkbox of the
 * screen "Meus dados > Rankings"): each item writes {@code vis_allow_linkedin_viewing}, whose writes are asynchronous.
 */
public enum VisLinkedinViewingChanges {
	/** Shows the address in the rankings: the address enters {@code vis_allow_linkedin_viewing}. */
	allow {
		void change(CcpJsonRepresentation allowKey) {
			VisEntityAllowLinkedinViewing.ENTITY.save(allowKey);
		}
	},
	/** Hides the address in the rankings: the address leaves {@code vis_allow_linkedin_viewing}. */
	disallow {
		void change(CcpJsonRepresentation allowKey) {
			VisEntityAllowLinkedinViewing.ENTITY.delete(allowKey);
		}
	},
	;

	/**
	 * Writes the change in {@code vis_allow_linkedin_viewing}.
	 * @param allowKey the LinkedIn address of the resume, the key of the entity
	 */
	abstract void change(CcpJsonRepresentation allowKey);
}
