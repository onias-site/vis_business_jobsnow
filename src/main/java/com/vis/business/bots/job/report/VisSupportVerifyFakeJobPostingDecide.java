package com.vis.business.bots.job.report;

import com.ccp.business.CcpBusiness;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.flow.CcpErrorFlowDisturb;
import com.jn.json.fields.validation.JnJsonCommonsFields;

/**
 * Second step of the {@code verifyFakeJobPostingReport} command: is the job posting fake? "Confirmar", "Negar" or
 * "Inconclusiva" ({@link VisSupportVerifyFakeJobPostingDecisions}), compared without accents and case; each one closes the
 * report and ends the session. Any other answer is asked again ({@code invalidAnswer}).
 */
public class VisSupportVerifyFakeJobPostingDecide implements CcpBusiness {
	/** The single instance: the class keeps no state. */
	public final static VisSupportVerifyFakeJobPostingDecide INSTANCE = new VisSupportVerifyFakeJobPostingDecide();

	private VisSupportVerifyFakeJobPostingDecide() {}

	/**
	 * Handles the answer of the operator.
	 * @param json the session, with the parameters of the command and the answer
	 * @return never returns normally
	 * @throws CcpErrorFlowDisturb with the status of the decision or {@code invalidAnswer}
	 */
	public CcpJsonRepresentation apply(CcpJsonRepresentation json) {
		String typedValue = json.getAsString(JnJsonCommonsFields.typedValue);
		String answer = VisSupportVerifyFakeJobPostingConversation.normalize(typedValue);
		VisSupportVerifyFakeJobPostingDecisions[] decisions = VisSupportVerifyFakeJobPostingDecisions.values();
		for (VisSupportVerifyFakeJobPostingDecisions decision : decisions) {
			boolean notThisDecision = false == decision.answers.contains(answer);

			if(notThisDecision) {
				continue;
			}

			decision.decide(json, this);
			VisSupportVerifyFakeJobPostingConversation.closeTheReport(json);
			CcpJsonRepresentation jsonWithReply = VisSupportVerifyFakeJobPostingConversation.reply(json, decision.reply);
			return decision.status.throwException(jsonWithReply);
		}
		CcpJsonRepresentation jsonAskingAgain = VisSupportVerifyFakeJobPostingConversation.replyAskingAgain(json);
		return VisSupportVerifyFakeJobPostingStatus.invalidAnswer.throwException(jsonAskingAgain);
	}
}
