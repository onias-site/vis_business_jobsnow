package com.vis.business.bots;

import com.ccp.decorators.CcpJsonFieldName;

/**
 * How each command of {@link VisSupportBotCommands} and {@link VisUserBotCommands} is typed in Portuguese (without the {@code /}): the item is the
 * canonical name of the command and {@link #getValue()} its name in Portuguese. Seeded in {@code JnEntityBotCommandName};
 * the canonical name stays valid in every language, and in English it is the name itself.
 */
public enum VisCommandNamesInPortuguese implements CcpJsonFieldName{
	/** {@code /ajustarHierarquiaDeHabilidades}. */
	fixSkillHierarchy { public String getValue() { return "ajustarHierarquiaDeHabilidades"; } },
	/** {@code /avaliarSugestaoDeHabilidade}. */
	reviewSkillSuggestion { public String getValue() { return "avaliarSugestaoDeHabilidade"; } },
	/** {@code /verificarEnderecoDoLinkedin}. */
	verifyLinkedinAddress { public String getValue() { return "verificarEnderecoDoLinkedin"; } },
	/** {@code /salvarRh}. */
	saveRecruiter { public String getValue() { return "salvarRh"; } },
	/** {@code /salvarVaga}. */
	saveJobPosting { public String getValue() { return "salvarVaga"; } },
	/** {@code /salvarVagaJr}. */
	saveJuniorJobPosting { public String getValue() { return "salvarVagaJr"; } },
	/** {@code /excluirRh}. */
	deleteRecruiter { public String getValue() { return "excluirRh"; } },
	/** {@code /receberVagasAderentesAoMeuPerfil} (until 2026-12-03 {@code /receberMensagens}), of the user bot ({@link VisUserBotCommands}). */
	receiveMessages { public String getValue() { return "receberVagasAderentesAoMeuPerfil"; } },
	/** {@code /salvarHabilidade}. */
	saveSkill { public String getValue() { return "salvarHabilidade"; } },
	/** {@code /alterarHierarquiaDeHabilidades}. */
	changeSkillHierarchy { public String getValue() { return "alterarHierarquiaDeHabilidades"; } },
	/** {@code /verificarDenunciaDeVagaFalsa}. */
	verifyFakeJobPostingReport { public String getValue() { return "verificarDenunciaDeVagaFalsa"; } },
	;
}
