package com.vis.entities;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityAsyncWriter;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityDisposable;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.enums.CcpEntityExpurgableOptions;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.decorators.interfaces.CcpEntityConfigurator;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.ccp.json.validations.fields.annotations.CcpJsonFieldValidatorRequired;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.entities.decorators.engine.JnAsyncWriterEntity;
import com.jn.entities.decorators.engine.JnDisposableEntity;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.jn.json.fields.validation.JnJsonCommonsFields;

/**
 * The text of the position that a logged user shared with the link of a search of resumes (since 2026-11-26): in the
 * screen {@code curriculos/buscar}, "Copiar este link para enviar para alguém" with the text of the position filled in
 * (and, when the user is not logged, the confirmation of putting it in the link) saves the text here, under the id of the
 * filters ({@link VisEntityResumeFilter}) and the e-mail of the user, and the link gets {@code &email=<e-mail>}. Opened
 * with both parameters, the screen reads the filters and this text in one union all
 * ({@code VisBusinessGetTheResumeFilter}), fills the text in and shows the skills found in it. The same user sharing the
 * same filters again replaces the text.
 * <p>
 * Since 2026-11-28 the text is disposable by day: it lasts 24 hours after its last save, by the copy in
 * {@code jn_disposable_record}, and is purged afterwards, so the same filters may have a text again on the next day (a
 * job posting of {@code /salvarVaga} or of a group is refused only while the text of its filters lasts). The texts saved
 * before were moved to the day 27/11/2026, as written at 22:00 (script 136).
 * <p>
 * Since 2026-11-30 the text is disposable by week: it lasts 7 days after its last save, and a job posting whose filters
 * already have a text is refused for those 7 days. The texts of then were moved to the week of their write, as written
 * at the moment kept by their copy (script 138).
 * <p>
 * Since 2026-11-30 its writes are asynchronous: the save of a disposable entity goes through the bulk, which the vis API
 * does not have (since 2026-11-15), so the API only publishes the save to the queue of this entity and the consumer
 * writes it.
 */
@CcpEntityCache(3600)
@CcpEntityAsyncWriter(JnAsyncWriterEntity.class)
@CcpEntityDisposable(value = JnDisposableEntity.class, timeOption = CcpEntityExpurgableOptions.weekly)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityResumeFilterDescription.Fields.class)
public class VisEntityResumeFilterDescription implements CcpEntityConfigurator {
	/** The single instance: the class keeps no state. */
	public final static VisEntityResumeFilterDescription INSTANCE = new VisEntityResumeFilterDescription();

	private VisEntityResumeFilterDescription() {}

	/** The entity {@code vis_resume_filter_description}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityResumeFilterDescription.class).entityInstance;

	/** The fields of the entity, with their validation rules. */
	public static enum Fields implements CcpJsonFieldName{
		/**
		 * The id of the filters ({@code vis_resume_filter}): the SHA-1 the search answered, up to 40 hexadecimal
		 * characters, with the sign of the hash of the Java when negative ({@code CcpHashDecorator}: 41 characters). Since
		 * 2026-12-08 the text of a job posting of {@code /salvarVaga} or of a group with a contact is kept under the id of
		 * the filters followed by {@code _} and the SHA-1 of the contact (up to 83 characters): job postings with the same
		 * skills and different contacts each have their own text.
		 */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(minLength = 1, maxLength = 83, regexValidation = "^-?[0-9a-fA-F]+(_-?[0-9a-fA-F]+)?$")
		filterId,

		/** The e-mail of the logged user who shared the link, stored as its hash. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonCopyFieldValidationsFrom(JnJsonCommonsFields.class)
		email,

		/** The text of the position (or the description of the skills), from 100 to 5,000 characters, as the position. */
		@CcpJsonFieldValidatorRequired
		@CcpJsonFieldTypeString(minLength = 100, maxLength = 5000)
		description,
		;
	}
}
