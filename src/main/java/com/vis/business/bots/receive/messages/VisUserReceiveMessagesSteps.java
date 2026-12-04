package com.vis.business.bots.receive.messages;

/**
 * The steps of {@code /receiveMessages} after the first one (which has the name of the command and asks the e-mail).
 */
public enum VisUserReceiveMessagesSteps {
	/** Receives the typed e-mail (since 2026-12-03; until then the e-mail was a parameter of the command). */
	receiveMessagesEmail,
	/** Receives the typed token. */
	receiveMessagesToken,
	;
}
