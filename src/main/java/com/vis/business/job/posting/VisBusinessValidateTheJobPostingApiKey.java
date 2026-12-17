package com.vis.business.job.posting;

import com.ccp.business.CcpBusiness;
import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpHashDecorator;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.decorators.CcpStringDecorator;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityMetaData;
import com.ccp.hash.CcpHashAlgorithm;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.vis.entities.VisEntityJobPostingApiKey;
import com.vis.status.VisProcessStatusJobPostingOfTheUser;

/**
 * Validates the API key of the endpoints of the job postings (since 2026-12-16), in place of the session of a login: the
 * vis API runs it, only on {@code POST /resume/{email}/job-postings}, which saves one, and, since 2026-12-17, on
 * {@code GET /resume/{email}/job-postings/ddd/{ddd}}, which lists the ones of a ddd, when the request brings the header
 * {@code apiKey}. The key must be in {@code vis_job_posting_api_key} (by its SHA-256, one read by id), have been issued to
 * the e-mail of the path and not have expired; otherwise {@code invalidApiKey} (401), the same answer for the three
 * cases. A key accepted lets the request go on as is, without session: neither the user agent nor the address of the
 * client is checked.
 */
public class VisBusinessValidateTheJobPostingApiKey implements CcpBusiness {

	/** The key sent in the header {@code apiKey}. */
	private final String apiKey;

	/**
	 * Keeps the key of the request.
	 * @param apiKey the key sent in the header {@code apiKey}
	 */
	public VisBusinessValidateTheJobPostingApiKey(String apiKey) {
		this.apiKey = apiKey;
	}

	/**
	 * The SHA-256 of a key, as {@code vis_job_posting_api_key} keeps it.
	 * @param apiKey the key
	 * @return the hash
	 */
	public static String hashOf(String apiKey) {
		CcpStringDecorator apiKeyDecorator = new CcpStringDecorator(apiKey);
		CcpHashDecorator hashDecorator = apiKeyDecorator.hash();
		String hash = hashDecorator.asString(CcpHashAlgorithm.SHA256);
		return hash;
	}

	/**
	 * Accepts the request when the key is valid for the e-mail of the path.
	 * @param json the request, with the {@code email} of the path
	 * @return the request, when the key is valid
	 * @throws com.ccp.flow.CcpErrorFlowDisturb with {@code invalidApiKey}, when it is not
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String apiKeyHash = hashOf(this.apiKey);
		CcpJsonRepresentation key = CcpOtherConstants.EMPTY_JSON.put(VisEntityJobPostingApiKey.Fields.apiKeyHash, apiKeyHash);
		CcpEntityMetaData apiKeyMetaData = VisEntityJobPostingApiKey.ENTITY.getEntityMetaData();
		CcpJsonRepresentation record = apiKeyMetaData.getOneByIdOrHandleItIfThisIdWasNotFound(key, notFound -> CcpOtherConstants.EMPTY_JSON);
		boolean unknownKey = record.isEmpty();

		if(unknownKey) {
			return VisProcessStatusJobPostingOfTheUser.invalidApiKey.throwException(CcpOtherConstants.EMPTY_JSON);
		}

		String email = json.getAsString(JnJsonCommonsFields.email);
		String posterEmail = VisJobPostingLocks.hashOf(email);
		String emailOfTheKey = record.getAsString(VisEntityJobPostingApiKey.Fields.posterEmail);
		boolean anotherEmail = false == posterEmail.equals(emailOfTheKey);

		if(anotherEmail) {
			return VisProcessStatusJobPostingOfTheUser.invalidApiKey.throwException(CcpOtherConstants.EMPTY_JSON);
		}

		long expiresAt = record.getAsLongNumber(VisEntityJobPostingApiKey.Fields.expiresAt);
		long now = System.currentTimeMillis();
		boolean expired = now >= expiresAt;

		if(expired) {
			return VisProcessStatusJobPostingOfTheUser.invalidApiKey.throwException(CcpOtherConstants.EMPTY_JSON);
		}

		return json;
	}
}
