package com.vis.entities;

import java.util.ArrayList;
import java.util.List;

import com.ccp.constants.CcpOtherConstants;
import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityDisposable;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.decorators.enums.CcpEntityExpurgableOptions;
import com.ccp.especifications.db.utils.entity.decorators.interfaces.CcpEntityConfigurator;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorArray;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.jn.business.messages.JnEmailFooter;
import com.jn.entities.JnEntityEmailParametersToSend;
import com.jn.entities.JnEntityEmailTemplateMessage;
import com.jn.entities.decorators.engine.JnDisposableEntity;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.jn.json.fields.validation.JnJsonCommonsFields;
import com.jn.utils.JnLanguage;
import com.vis.business.recruiter.resumes.VisBusinessSendResumesToRecruiters;
import com.vis.business.recruiter.resumes.VisRecruiterResumesFields;
import com.vis.business.recruiter.resumes.VisRecruiterResumesSystemParameters;
import com.vis.business.recruiter.resumes.VisRecruiterResumesTexts;
import com.vis.business.job.posting.VisBusinessBuildTheCandidateJobPostingsEmail;
import com.vis.messages.VisMessages;

/**
 * The resumes of the last e-mail of each recruiter, every one of them, also the ones beyond the 30 the e-mail shows:
 * written by {@link VisBusinessSendResumesToRecruiters} before the e-mail goes out, and read by id (the e-mail of the
 * recruiter logged in) by the screen "see all" of the front end, so that the screen runs no query (OQL). Kept for a
 * day: the next e-mail writes it again.
 *
 * <p>Its seeds are the texts of the table ({@link VisRecruiterResumesTexts}), the template of the e-mail in Portuguese
 * and English and its sending parameters, with the LinkedIn of who signs the e-mail and the addresses of the front end
 * and of the API of vis.
 */
@CcpEntityCache(3600)
@CcpEntityDisposable(value = JnDisposableEntity.class, timeOption = CcpEntityExpurgableOptions.daily)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityRecruiterResumes.Fields.class)
public class VisEntityRecruiterResumes implements CcpEntityConfigurator {
	/** The single instance: the class keeps no state. */
	public final static VisEntityRecruiterResumes INSTANCE = new VisEntityRecruiterResumes();

	private VisEntityRecruiterResumes() {}

	/** The entity {@code vis_recruiter_resumes}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityRecruiterResumes.class).entityInstance;

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}).
	 */
	public static enum Fields implements CcpJsonFieldName{
		/** The {@code email} field: the primary key, the recruiter, validated as in {@code JnJsonCommonsFields}. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		email,

		/** The {@code resumes} field: required, the rows of the table, as the e-mail shows them. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldValidatorArray(minSize = 1)
		resumes,
		;
	}

	/** The values of the sending parameters of the e-mail. */
	static enum Parameters implements CcpJsonFieldName {
		SENDER { public String getValue() { return "curriculos@onias.site"; } },
		ONIAS_LINKEDIN { public String getValue() { return "https://www.linkedin.com/in/onias85/"; } },
		FRONTEND_URL { public String getValue() { return "http://localhost:3000"; } },
		VIS_API_URL { public String getValue() { return "http://localhost:8081"; } },
	}

	/**
	 * The highlighted notice of the e-mails of resumes (the daily one and, since 2026-11-27, the one of a job posting), with
	 * inline styles, which the e-mail clients keep: since 2026-11-27 it announces that each position registered receives
	 * the resumes that match it, linked to the screen of the registered positions ({frontendUrl} comes from the sending
	 * parameters).
	 */
	static enum Notice implements CcpJsonFieldName {
		PORTUGUESE { public String getValue() { return "<p style=\"background-color: #FFF4CC; border-left: 6px solid #F5A623; padding: 12px 16px; "
				+ "font-size: 17px; font-weight: bold; color: #333333;\">&#128226; Novidade: agora cada vaga cadastrada no onias.site recebe, "
				+ "<span style=\"color: #D35400;\">gratuitamente</span>, os currículos aderentes a ela! "
				+ "<a href=\"{frontendUrl}/curriculos/vagas-cadastradas\" target=\"_blank\" style=\"color: #D35400;\">Clique aqui e cadastre a sua vaga</a>.</p>"; } },
		ENGLISH { public String getValue() { return "<p style=\"background-color: #FFF4CC; border-left: 6px solid #F5A623; padding: 12px 16px; "
				+ "font-size: 17px; font-weight: bold; color: #333333;\">&#128226; New: now each position registered on onias.site receives, "
				+ "<span style=\"color: #D35400;\">for free</span>, the resumes that match it! "
				+ "<a href=\"{frontendUrl}/curriculos/vagas-cadastradas\" target=\"_blank\" style=\"color: #D35400;\">Click here and register your position</a>.</p>"; } },
	}

	/** The pieces of the invitation to the legacy candidates: the greeting and the preview of the resume, with the table. */
	static enum PreviewPieces implements CcpJsonFieldName {
		GREETING_PORTUGUESE { public String getValue() { return "<p>Olá, aqui é o <a href=\"{oniasLinkedin}\" target=\"_blank\">Onias</a>, do Onias.Site. "
				+ "Você cadastrou o seu currículo conosco há algum tempo.</p>"; } },
		GREETING_ENGLISH { public String getValue() { return "<p>Hello, this is <a href=\"{oniasLinkedin}\" target=\"_blank\">Onias</a>, from Onias.Site. "
				+ "You registered your resume with us some time ago.</p>"; } },
		PREVIEW_PORTUGUESE { public String getValue() { return "<h4>Como o recrutador verá o seu currículo</h4>"
				+ "<p>Esta é uma prévia feita com os dados do seu cadastro antigo, que podem estar desatualizados. No formulário, você confere e corrige cada um deles, e completa o que faltar.</p>"
				+ "{resumesTable}"; } },
		PREVIEW_ENGLISH { public String getValue() { return "<h4>How the recruiter will see your resume</h4>"
				+ "<p>This is a preview made with the data of your old registration, which may be out of date. In the form, you check and correct each of them, and fill in what is missing.</p>"
				+ "{resumesTable}"; } },
	}

	/** The style of the e-mail, the same of the legacy e-mail to the recruiters ({@code vaga.html}). */
	static enum Style implements CcpJsonFieldName {
		CSS { public String getValue() { return "<style>"
				+ "p,h4{font-family: \"Trebuchet MS\", Arial, Helvetica, sans-serif; width: 90%;}"
				+ "#customers {font-family: \"Trebuchet MS\", Arial, Helvetica, sans-serif; border-collapse: collapse; width: 100%;}"
				+ "#customers td, #customers th {border: 1px solid #ddd; padding: 8px; vertical-align: top;}"
				+ "#customers tr:nth-child(even){background-color: #f2f2f2;}"
				+ "#customers tr:hover {background-color: #ddd;}"
				+ "#customers th {padding-top: 12px; padding-bottom: 12px; text-align: left; background-color: #7FBCEC; color: white;}"
				+ "#customers p {margin: 2px 0;}"
				+ "</style>"; } },
	}

	/**
	 * The texts of the table, the template of the e-mail (Portuguese and English) and its sending parameters.
	 * @return the seed records
	 */
	public List<CcpBulkItem> getFirstRecordsToInsert() {
		String templateId = VisMessages.VisNotifyRecruiterAboutResumes.class.getName();
		String css = Style.CSS.getValue();
		String oniasLinkedin = "{" + VisRecruiterResumesFields.oniasLinkedin + "}";
		String totalOfResumes = "{" + VisRecruiterResumesFields.totalOfResumes + "}";
		String unsubscribeLink = "{" + VisRecruiterResumesFields.unsubscribeLink + "}";
		String resumesTable = "{" + VisRecruiterResumesFields.resumesTable + "}";
		String seeAll = "{" + VisRecruiterResumesFields.seeAll + "}";
		String seeAllUrl = "{" + VisRecruiterResumesFields.seeAllUrl + "}";
		String frontendUrlPlaceholder = "{" + VisRecruiterResumesFields.frontendUrl + "}";
		String topSkills = "{" + VisRecruiterResumesFields.topSkills + "}";
		String otherSkills = "{" + VisRecruiterResumesFields.otherSkills + "}";

		String portugueseMessage = "<html><head>" + css + "</head><body>"
				+ "<p>Olá, caso você não me conheça ou não se lembre de mim, sou o <a href=\"" + oniasLinkedin + "\" target=\"_blank\">Onias</a>.</p>"
				+ "<p>Seguem os currículos inseridos ou alterados no <a href=\"" + frontendUrlPlaceholder + "\" target=\"_blank\">onias.site</a> dos últimos 7 dias "
				+ totalOfResumes + " no total (<a href=\"" + seeAllUrl + "\" target=\"_blank\">ver todos</a>).</p>"
				+ Notice.PORTUGUESE.getValue()
				+ "<p><strong>Caso não queira mais receber este tipo de e-mail, favor <a href=\"" + unsubscribeLink + "\" target=\"_blank\">clicar aqui</a></strong>.</p>"
				+ "<p>Ao abordar o candidato encontrado aqui no nosso site, sempre lhe diga que o encontrou aqui, isso ajuda muito o nosso trabalho "
				+ "de lhes entregar currículos gratuitamente.</p>"
				+ resumesTable
				+ "<p>" + seeAll + "</p>"
				+ "<p>Dica para sucesso em abordagem a candidatos: ao abordar o dono do currículo que te interessou, por favor, dê preferência a meios menos invasivos "
				+ "de comunicação do que chamada telefônica ou chamada de WhatsApp. Exemplo: envie mensagem por WhatsApp, LinkedIn ou e-mail e espere o candidato responder.</p>"
				+ "<p>Caso haja problemas em abrir o LinkedIn do candidato, nos avise.</p>"
				+ JnEmailFooter.portuguese.getValue()
				+ "</body></html>";
		String englishMessage = "<html><head>" + css + "</head><body>"
				+ "<p>Hello, in case you do not know me or do not remember me, I am <a href=\"" + oniasLinkedin + "\" target=\"_blank\">Onias</a>.</p>"
				+ "<p>Here are the resumes added or changed on <a href=\"" + frontendUrlPlaceholder + "\" target=\"_blank\">onias.site</a> in the last 7 days, "
				+ totalOfResumes + " in total (<a href=\"" + seeAllUrl + "\" target=\"_blank\">see all</a>).</p>"
				+ Notice.ENGLISH.getValue()
				+ "<p><strong>If you no longer want to receive this kind of e-mail, please <a href=\"" + unsubscribeLink + "\" target=\"_blank\">click here</a></strong>.</p>"
				+ "<p>When you contact a candidate found here on our site, always tell them you found them here: it helps a lot our work "
				+ "of delivering resumes to you for free.</p>"
				+ resumesTable
				+ "<p>" + seeAll + "</p>"
				+ "<p>A tip for approaching candidates: when you contact the owner of a resume you liked, please prefer less invasive ways of communication than "
				+ "a phone call or a WhatsApp call. For example: send a message by WhatsApp, LinkedIn or e-mail and wait for the candidate to answer.</p>"
				+ "<p>If you have any trouble opening the candidate's LinkedIn, please let us know.</p>"
				+ JnEmailFooter.english.getValue()
				+ "</body></html>";

		CcpJsonRepresentation templateWithTemplateId = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.templateId, templateId);
		CcpJsonRepresentation portugueseTemplate = templateWithTemplateId
				.put(JnJsonCommonsFields.language, JnLanguage.portuguese)
				.put(JnJsonCommonsFields.subject, totalOfResumes + " currículos de " + topSkills + " e mais outras " + otherSkills + " habilidades gratuitos pra você!!!")
				.put(JnJsonCommonsFields.message, portugueseMessage);
		CcpJsonRepresentation englishTemplate = templateWithTemplateId
				.put(JnJsonCommonsFields.language, JnLanguage.english)
				.put(JnJsonCommonsFields.subject, totalOfResumes + " resumes of " + topSkills + " and " + otherSkills + " other skills for free for you!!!")
				.put(JnJsonCommonsFields.message, englishMessage);

		String sender = Parameters.SENDER.getValue();
		String oniasLinkedinAddress = Parameters.ONIAS_LINKEDIN.getValue();
		String frontendUrl = Parameters.FRONTEND_URL.getValue();
		String visApiUrl = Parameters.VIS_API_URL.getValue();
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.sender, sender)
				.put(JnJsonCommonsFields.subjectType, templateId)
				.put(JnJsonCommonsFields.templateId, templateId)
				.addToItem(JnJsonCommonsFields.moreParameters, VisRecruiterResumesFields.oniasLinkedin, oniasLinkedinAddress)
				.addToItem(JnJsonCommonsFields.moreParameters, VisRecruiterResumesFields.frontendUrl, frontendUrl)
				.addToItem(JnJsonCommonsFields.moreParameters, VisRecruiterResumesFields.visApiUrl, visApiUrl);

		List<CcpBulkItem> templateItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityEmailTemplateMessage.ENTITY, portugueseTemplate, englishTemplate);
		List<CcpBulkItem> parametersItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityEmailParametersToSend.ENTITY, parameters);
		List<CcpBulkItem> textItems = VisRecruiterResumesTexts.getSeeds();
		List<CcpBulkItem> invitationSeeds = this.getInvitationSeeds();
		List<CcpBulkItem> systemParameterItems = VisRecruiterResumesSystemParameters.getSeeds();
		List<CcpBulkItem> jobPostingSeeds = this.getJobPostingSeeds();
		List<CcpBulkItem> candidateJobPostingsSeeds = this.getCandidateJobPostingsSeeds();

		List<CcpBulkItem> firstRecords = new ArrayList<>(templateItems);
		firstRecords.addAll(parametersItems);
		firstRecords.addAll(textItems);
		firstRecords.addAll(invitationSeeds);
		firstRecords.addAll(systemParameterItems);
		firstRecords.addAll(jobPostingSeeds);
		firstRecords.addAll(candidateJobPostingsSeeds);
		return firstRecords;
	}

	/**
	 * The template and the sending parameters of the e-mail of the resumes of a job posting (since 2026-11-27,
	 * {@code VisNotifyRecruiterAboutResumesOfTheJobPosting}): the e-mail of resumes with the text of the job posting in
	 * place of the paragraph of the last 7 days, without the paragraph "see all", and the subject of the first line of the
	 * text ({@code jobPostingSubject}, singular or plural by {@code VisRecruiterResumesTexts}). The sending parameters are
	 * the same of the daily e-mail.
	 * @return the seed records
	 */
	public List<CcpBulkItem> getJobPostingSeeds() {
		String templateId = VisMessages.VisNotifyRecruiterAboutResumesOfTheJobPosting.class.getName();
		String css = Style.CSS.getValue();
		String oniasLinkedin = "{" + VisRecruiterResumesFields.oniasLinkedin + "}";
		String unsubscribeLink = "{" + VisRecruiterResumesFields.unsubscribeLink + "}";
		String resumesTable = "{" + VisRecruiterResumesFields.resumesTable + "}";
		String recruiterEmail = "{" + VisRecruiterResumesFields.recruiterEmail + "}";
		String jobPosting = "{" + VisRecruiterResumesFields.jobPosting + "}";
		String jobPostingSubject = "{" + VisRecruiterResumesFields.jobPostingSubject + "}";

		String portugueseMessage = "<html><head>" + css + "</head><body>"
				+ "<p>Olá, caso você não me conheça ou não se lembre de mim, sou o <a href=\"" + oniasLinkedin + "\" target=\"_blank\">Onias</a>.</p>"
				+ "<p>Associado ao seu e-mail " + recruiterEmail + " foi postada uma vaga<br/><br/>" + jobPosting + "</p>"
				+ Notice.PORTUGUESE.getValue()
				+ "<p><strong>Caso não queira mais receber este tipo de e-mail, favor <a href=\"" + unsubscribeLink + "\" target=\"_blank\">clicar aqui</a></strong>.</p>"
				+ "<p>Ao abordar o candidato encontrado aqui no nosso site, sempre lhe diga que o encontrou aqui, isso ajuda muito o nosso trabalho "
				+ "de lhes entregar currículos gratuitamente.</p>"
				+ resumesTable
				+ "<p>Dica para sucesso em abordagem a candidatos: ao abordar o dono do currículo que te interessou, por favor, dê preferência a meios menos invasivos "
				+ "de comunicação do que chamada telefônica ou chamada de WhatsApp. Exemplo: envie mensagem por WhatsApp, LinkedIn ou e-mail e espere o candidato responder.</p>"
				+ "<p>Caso haja problemas em abrir o LinkedIn do candidato, nos avise.</p>"
				+ JnEmailFooter.portuguese.getValue()
				+ "</body></html>";
		String englishMessage = "<html><head>" + css + "</head><body>"
				+ "<p>Hello, in case you do not know me or do not remember me, I am <a href=\"" + oniasLinkedin + "\" target=\"_blank\">Onias</a>.</p>"
				+ "<p>A job posting was published with your e-mail " + recruiterEmail + "<br/><br/>" + jobPosting + "</p>"
				+ Notice.ENGLISH.getValue()
				+ "<p><strong>If you no longer want to receive this kind of e-mail, please <a href=\"" + unsubscribeLink + "\" target=\"_blank\">click here</a></strong>.</p>"
				+ "<p>When you contact a candidate found here on our site, always tell them you found them here: it helps a lot our work "
				+ "of delivering resumes to you for free.</p>"
				+ resumesTable
				+ "<p>A tip for approaching candidates: when you contact the owner of a resume you liked, please prefer less invasive ways of communication than "
				+ "a phone call or a WhatsApp call. For example: send a message by WhatsApp, LinkedIn or e-mail and wait for the candidate to answer.</p>"
				+ "<p>If you have any trouble opening the candidate's LinkedIn, please let us know.</p>"
				+ JnEmailFooter.english.getValue()
				+ "</body></html>";

		CcpJsonRepresentation templateWithTemplateId = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.templateId, templateId)
				.put(JnJsonCommonsFields.subject, jobPostingSubject);
		CcpJsonRepresentation portugueseTemplate = templateWithTemplateId
				.put(JnJsonCommonsFields.language, JnLanguage.portuguese)
				.put(JnJsonCommonsFields.message, portugueseMessage);
		CcpJsonRepresentation englishTemplate = templateWithTemplateId
				.put(JnJsonCommonsFields.language, JnLanguage.english)
				.put(JnJsonCommonsFields.message, englishMessage);

		String sender = Parameters.SENDER.getValue();
		String oniasLinkedinAddress = Parameters.ONIAS_LINKEDIN.getValue();
		String frontendUrl = Parameters.FRONTEND_URL.getValue();
		String visApiUrl = Parameters.VIS_API_URL.getValue();
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.sender, sender)
				.put(JnJsonCommonsFields.subjectType, templateId)
				.put(JnJsonCommonsFields.templateId, templateId)
				.addToItem(JnJsonCommonsFields.moreParameters, VisRecruiterResumesFields.oniasLinkedin, oniasLinkedinAddress)
				.addToItem(JnJsonCommonsFields.moreParameters, VisRecruiterResumesFields.frontendUrl, frontendUrl)
				.addToItem(JnJsonCommonsFields.moreParameters, VisRecruiterResumesFields.visApiUrl, visApiUrl);

		List<CcpBulkItem> templateItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityEmailTemplateMessage.ENTITY, portugueseTemplate, englishTemplate);
		List<CcpBulkItem> parametersItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityEmailParametersToSend.ENTITY, parameters);
		List<CcpBulkItem> jobPostingSeeds = new ArrayList<>(templateItems);
		jobPostingSeeds.addAll(parametersItems);
		return jobPostingSeeds;
	}

	/**
	 * The template and the sending parameters of the monthly e-mail of the job postings to the candidates (since
	 * 2026-12-11, {@code VisNotifyCandidateAboutJobPostingsOfTheWeek}): the opening with the links to the tab
	 * {@code posts} and to the resume, the cards of {@code VisBusinessBuildTheCandidateJobPostingsEmail}, the button "see
	 * all" when there are more than 10, and the links to the user bot and to the group of the job postings. The links to
	 * the front come from {@code frontendUrl} of the json of the sending, not from the parameters: the process passes it.
	 * @return the seed records
	 */
	public List<CcpBulkItem> getCandidateJobPostingsSeeds() {
		String templateId = VisMessages.VisNotifyCandidateAboutJobPostingsOfTheWeek.class.getName();
		String oniasLinkedin = "{" + VisRecruiterResumesFields.oniasLinkedin + "}";
		String frontendUrl = "{" + VisRecruiterResumesFields.frontendUrl + "}";
		String total = "{" + VisBusinessBuildTheCandidateJobPostingsEmail.Fields.totalJobPostings + "}";
		String list = "{" + VisBusinessBuildTheCandidateJobPostingsEmail.Fields.jobPostingsList + "}";
		String seeAll = "{" + VisBusinessBuildTheCandidateJobPostingsEmail.Fields.seeAllJobPostings + "}";
		String tabLink = frontendUrl + "/meus-dados/vagas?tab=posts";
		String resumeLink = frontendUrl + "/meus-dados/meu-curriculo";
		String userBotLink = CandidateJobPostingsLinks.USER_BOT.getValue();
		String groupLink = CandidateJobPostingsLinks.JOB_POSTINGS_GROUP.getValue();
		String start = CandidateJobPostingsHtml.START.getValue();
		String paragraph = CandidateJobPostingsHtml.PARAGRAPH.getValue();
		String link = CandidateJobPostingsHtml.LINK.getValue();
		String box = CandidateJobPostingsHtml.BOX.getValue();
		String title = CandidateJobPostingsHtml.TITLE.getValue();
		String end = CandidateJobPostingsHtml.END.getValue();

		String portugueseMessage = start
				+ "<p " + paragraph + ">Olá, aqui é o <a href=\"" + oniasLinkedin + "\" target=\"_blank\" " + link + ">Onias</a>, se você for à "
				+ "<a href=\"" + tabLink + "\" target=\"_blank\" " + link + ">nossa listagem de vagas</a> verá o seguinte (caso já tenha cadastrado o seu currículo "
				+ "<a href=\"" + resumeLink + "\" target=\"_blank\" " + link + ">aqui</a>):</p>"
				+ "<h2 " + title + ">" + total + " vagas encontradas na última semana para o seu currículo</h2>"
				+ list + seeAll
				+ "<div " + box + ">"
				+ "<p " + paragraph + ">Caso queira ser notificado no exato momento em que encontrarmos uma vaga aderente ao seu perfil, basta "
				+ "<a href=\"" + userBotLink + "\" target=\"_blank\" " + link + ">clicar aqui</a>.</p>"
				+ "<p " + paragraph + ">Caso queira ver todas as nossas quase 200 vagas diárias, <a href=\"" + groupLink + "\" target=\"_blank\" " + link + ">clique aqui</a>.</p>"
				+ "</div>"
				+ JnEmailFooter.portuguese.getValue()
				+ end;
		String englishMessage = start
				+ "<p " + paragraph + ">Hello, this is <a href=\"" + oniasLinkedin + "\" target=\"_blank\" " + link + ">Onias</a>. If you go to "
				+ "<a href=\"" + tabLink + "\" target=\"_blank\" " + link + ">our list of jobs</a> you will see the following (in case you have already registered your resume "
				+ "<a href=\"" + resumeLink + "\" target=\"_blank\" " + link + ">here</a>):</p>"
				+ "<h2 " + title + ">" + total + " jobs found last week for your resume</h2>"
				+ list + seeAll
				+ "<div " + box + ">"
				+ "<p " + paragraph + ">If you want to be notified the very moment we find a job that matches your profile, just "
				+ "<a href=\"" + userBotLink + "\" target=\"_blank\" " + link + ">click here</a>.</p>"
				+ "<p " + paragraph + ">If you want to see all of our almost 200 daily jobs, <a href=\"" + groupLink + "\" target=\"_blank\" " + link + ">click here</a>.</p>"
				+ "</div>"
				+ JnEmailFooter.english.getValue()
				+ end;

		CcpJsonRepresentation templateWithTemplateId = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.templateId, templateId);
		CcpJsonRepresentation portugueseTemplate = templateWithTemplateId
				.put(JnJsonCommonsFields.language, JnLanguage.portuguese)
				.put(JnJsonCommonsFields.subject, "Veja gratuitamente as " + total + " vagas encontradas na última semana para o seu currículo.")
				.put(JnJsonCommonsFields.message, portugueseMessage);
		CcpJsonRepresentation englishTemplate = templateWithTemplateId
				.put(JnJsonCommonsFields.language, JnLanguage.english)
				.put(JnJsonCommonsFields.subject, "See for free the " + total + " jobs found last week for your resume.")
				.put(JnJsonCommonsFields.message, englishMessage);

		String sender = Parameters.SENDER.getValue();
		String oniasLinkedinAddress = Parameters.ONIAS_LINKEDIN.getValue();
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.sender, sender)
				.put(JnJsonCommonsFields.subjectType, templateId)
				.put(JnJsonCommonsFields.templateId, templateId)
				.addToItem(JnJsonCommonsFields.moreParameters, VisRecruiterResumesFields.oniasLinkedin, oniasLinkedinAddress);

		List<CcpBulkItem> templateItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityEmailTemplateMessage.ENTITY, portugueseTemplate, englishTemplate);
		List<CcpBulkItem> parametersItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityEmailParametersToSend.ENTITY, parameters);
		List<CcpBulkItem> candidateJobPostingsSeeds = new ArrayList<>(templateItems);
		candidateJobPostingsSeeds.addAll(parametersItems);
		return candidateJobPostingsSeeds;
	}

	/** The addresses of Telegram of the monthly e-mail of the job postings to the candidates. */
	static enum CandidateJobPostingsLinks implements CcpJsonFieldName {
		USER_BOT { public String getValue() { return "https://t.me/onias_site_user_prd_bot"; } },
		JOB_POSTINGS_GROUP { public String getValue() { return "https://t.me/joinchat/q_PRgF_18n00NjEx"; } },
	}

	/** The frame of the monthly e-mail of the job postings to the candidates, with inline styles. */
	static enum CandidateJobPostingsHtml implements CcpJsonFieldName {
		START { public String getValue() { return "<!DOCTYPE html><html><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"></head>"
				+ "<body style=\"margin:0;padding:0;background:#f3f5f9;\">"
				+ "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background:#f3f5f9;\"><tr><td align=\"center\" style=\"padding:24px 12px;\">"
				+ "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"max-width:640px;background:#ffffff;border-radius:12px;"
				+ "font-family:'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#1f2937;\">"
				+ "<tr><td style=\"background:#0f2a5c;border-radius:12px 12px 0 0;padding:20px 28px;font-size:22px;font-weight:700;color:#ffffff;letter-spacing:0.02em;\">Onias.Site</td></tr>"
				+ "<tr><td style=\"padding:28px;\">"; } },
		PARAGRAPH { public String getValue() { return "style=\"margin:0 0 14px 0;font-size:15px;line-height:1.6;color:#1f2937;\""; } },
		TITLE { public String getValue() { return "style=\"margin:24px 0 16px 0;font-size:18px;line-height:1.4;color:#0f172a;\""; } },
		LINK { public String getValue() { return "style=\"color:#1f6feb;font-weight:600;text-decoration:none;\""; } },
		BOX { public String getValue() { return "style=\"margin:8px 0 8px 0;padding:18px 20px 4px 20px;background:#eef4ff;border-radius:8px;\""; } },
		END { public String getValue() { return "</td></tr></table></td></tr></table></body></html>"; } },
	}

	/**
	 * The template and the sending parameters of the invitation to the candidates of the legacy index. Apart from the other
	 * seeds because the process of the invitation writes only these: the others hold the addresses of the deploy.
	 * @return the seed records
	 */
	public List<CcpBulkItem> getInvitationSeeds() {
		String templateId = VisMessages.VisInviteLegacyCandidate.class.getName();
		String css = Style.CSS.getValue();
		String resumeFormLink = "{" + VisRecruiterResumesFields.resumeFormLink + "}";

		String portugueseMessage = "<html><head>" + css + "</head><body>"
				+ PreviewPieces.GREETING_PORTUGUESE.getValue()
				+ "<p>O JobsNow foi refeito e agora se chama Onias.Site. O seu cadastro antigo não aparece para os recrutadores do novo sistema. Eles recebem por e-mail os currículos inseridos ou alterados "
				+ "nos últimos 7 dias. Para entrar nesta lista, cadastre o seu currículo no novo formulário:</p>"
				+ "<p><strong><a href=\"" + resumeFormLink + "\" target=\"_blank\">Cadastrar meu currículo</a></strong></p>"
				+ "<p>No cadastro, você também pode informar as empresas para as quais não quer que o seu currículo seja enviado.</p>"
				+ PreviewPieces.PREVIEW_PORTUGUESE.getValue()
				+ JnEmailFooter.portuguese.getValue()
				+ "</body></html>";
		String englishMessage = "<html><head>" + css + "</head><body>"
				+ PreviewPieces.GREETING_ENGLISH.getValue()
				+ "<p>JobsNow was rebuilt and is now called Onias.Site. Your old registration does not reach the recruiters of the new system. They receive by e-mail the resumes added or changed "
				+ "in the last 7 days. To join this list, register your resume in the new form:</p>"
				+ "<p><strong><a href=\"" + resumeFormLink + "\" target=\"_blank\">Register my resume</a></strong></p>"
				+ "<p>In the form, you can also list the companies you do not want your resume to be sent to.</p>"
				+ PreviewPieces.PREVIEW_ENGLISH.getValue()
				+ JnEmailFooter.english.getValue()
				+ "</body></html>";

		CcpJsonRepresentation templateWithTemplateId = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.templateId, templateId);
		CcpJsonRepresentation portugueseTemplate = templateWithTemplateId
				.put(JnJsonCommonsFields.language, JnLanguage.portuguese)
				.put(JnJsonCommonsFields.subject, "Envie seu currículo para 2.000 recrutadores gratuitamente")
				.put(JnJsonCommonsFields.message, portugueseMessage);
		CcpJsonRepresentation englishTemplate = templateWithTemplateId
				.put(JnJsonCommonsFields.language, JnLanguage.english)
				.put(JnJsonCommonsFields.subject, "Send your resume to 2,000 recruiters for free")
				.put(JnJsonCommonsFields.message, englishMessage);

		String sender = Parameters.SENDER.getValue();
		String oniasLinkedinAddress = Parameters.ONIAS_LINKEDIN.getValue();
		CcpJsonRepresentation parameters = CcpOtherConstants.EMPTY_JSON
				.put(JnJsonCommonsFields.sender, sender)
				.put(JnJsonCommonsFields.subjectType, templateId)
				.put(JnJsonCommonsFields.templateId, templateId)
				.addToItem(JnJsonCommonsFields.moreParameters, VisRecruiterResumesFields.oniasLinkedin, oniasLinkedinAddress);

		List<CcpBulkItem> templateItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityEmailTemplateMessage.ENTITY, portugueseTemplate, englishTemplate);
		List<CcpBulkItem> parametersItems = CcpEntityConfigurator.super.toCreateBulkItems(JnEntityEmailParametersToSend.ENTITY, parameters);
		List<CcpBulkItem> invitationSeeds = new ArrayList<>(templateItems);
		invitationSeeds.addAll(parametersItems);
		return invitationSeeds;
	}
}
