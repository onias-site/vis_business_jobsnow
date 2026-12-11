package com.vis.business.job.posting;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpEmailDecorator;
import com.ccp.decorators.CcpHashDecorator;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.hash.CcpHashAlgorithm;
import com.vis.entities.VisEntityJobPostingLocked;

/**
 * The keys of {@code vis_job_posting_locked} (since 2026-12-10): the SHA-1 of the e-mail of the user, as the default
 * transformer of the e-mails gives it, and the decision that locks them.
 */
public final class VisJobPostingLocks {

	/** Utility class; not instantiable. */
	private VisJobPostingLocks() {}

	/**
	 * The SHA-1 of the e-mail, the same one the entities keep in place of the e-mail.
	 * @param email the e-mail as typed
	 * @return the hash
	 */
	public static String hashOf(String email) {
		CcpStringDecorator emailDecorator = new CcpStringDecorator(email);
		CcpEmailDecorator emailOfTheText = emailDecorator.email();
		CcpHashDecorator hashDecorator = emailOfTheText.hash();
		String hash = hashDecorator.asString(CcpHashAlgorithm.SHA1);
		return hash;
	}

	/**
	 * The key of the lock of a user.
	 * @param hashedEmail the SHA-1 of the e-mail of the user
	 * @param result the decision that locks them: {@code accepted} for who posted, {@code reverted} for who reported
	 * @return the key
	 */
	public static CcpJsonRepresentation getKey(String hashedEmail, VisJobPostingLockResult result) {
		CcpJsonRepresentation key = CcpOtherConstants.EMPTY_JSON
				.put(VisEntityJobPostingLocked.Fields.email, hashedEmail)
				.put(VisEntityJobPostingLocked.Fields.result, result);
		return key;
	}

	/**
	 * Locks the user for the month.
	 * @param hashedEmail the SHA-1 of the e-mail of the user
	 * @param result the decision that locks them
	 * @param type why the job posting was reported
	 */
	public static void lock(String hashedEmail, VisJobPostingLockResult result, String type) {
		CcpJsonRepresentation key = getKey(hashedEmail, result);
		CcpJsonRepresentation lock = key.put(VisEntityJobPostingLocked.Fields.type, type);
		VisEntityJobPostingLocked.ENTITY.save(lock);
	}
}
