package io.github.pylonmc.rebar.item

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.block.RebarBlock
import io.github.pylonmc.rebar.block.context.BlockCreateContext
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.entity.RebarEntity
import io.github.pylonmc.rebar.i18n.RebarArgument
import io.github.pylonmc.rebar.i18n.RebarTranslator.Companion.translator
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.papermc.paper.datacomponent.DataComponentTypes
import net.kyori.adventure.text.TranslatableComponent
import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataContainer
import org.jetbrains.annotations.ApiStatus
import org.jetbrains.annotations.Contract
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract

/**
 * RebarItems are wrappers around ItemStacks that allow you to easily add extra functionality.
 *
 * Unlike [RebarBlock] and [RebarEntity], RebarItem isn't persisted in memory, so you should
 * avoid storing any fields in your RebarItem classes. Instead, use the stack's [PersistentDataContainer]
 * to store data persistently.
 *
 * An implementation of RebarItem must have a constructor that takes an [ItemStack] as its only parameter.
 * This will be used to load an in-world ItemStack as this particular RebarItem class.
 */
open class RebarItem(val stack: ItemStack) : Keyed {

    private val key =
        stack.persistentDataContainer.get(RebarItemSchema.rebarItemKeyKey)!!

    /**
     * Additional data about the item's type.
     */
    val schema = RebarRegistry.ITEMS.getOrThrow(key)

    val addon = schema.addon
    val rebarBlock = schema.rebarBlockKey
    val isDisabled = schema.isDisabled
    val research get() = schema.research

    /**
     * Invoked after the item has been deserialized from PDC
     */
    @ApiStatus.OverrideOnly
    protected open fun postDeserialize() {}

    /**
     * Returns settings associated with the item.
     *
     * Shorthand for `ConfigSection.fromSettings(getKey())`
     */
    fun getSettings() = ConfigSection.fromSettings(key)

    /**
     * Shorthand for getSettings().get(...)
     */
    fun <T> getSetting(key: String, adapter: ConfigAdapter<T>)
        = getSettings().get(key, adapter)

    /**
     * Shorthand for getSettings().get(...)
     */
    fun <T> getSetting(key: String, adapter: ConfigAdapter<T>, defaultValue: T)
        = getSettings().get(key, adapter, defaultValue)

    /**
     * Shorthand for getSettings().get(...)
     */
    fun <T> getSetting(key: String, adapter: ConfigAdapter<T>, defaultValue: () -> T)
        = getSettings().get(key, adapter, defaultValue)

    /**
     * Shorthand for getSettings().getOrThrow(...)
     */
    fun <T> getSettingOrThrow(key: String, adapter: ConfigAdapter<T>)
        = getSettings().getOrThrow(key, adapter)

    override fun equals(other: Any?): Boolean = key == (other as? RebarItem)?.key

    override fun hashCode(): Int = key.hashCode()

    override fun getKey(): NamespacedKey = key

    /**
     * Returns the list of placeholders to be substituted into the item's lore.
     *
     * Each placeholder is written as `%placeholder_name%` in the lore.
     */
    open fun getPlaceholders(): List<RebarArgument> = emptyList()

    /**
     * Checks if the block associated with this item can be placed in the given context.
     */
    open fun prePlace(context: BlockCreateContext): Boolean = schema.prePlace(context)

    /**
     * Places the block associated with this item, if it exists.
     */
    open fun place(context: BlockCreateContext): RebarBlock? = schema.place(context)

    @OptIn(ExperimentalContracts::class)
    companion object {

        private val nameWarningsSuppressed: MutableSet<NamespacedKey> = mutableSetOf()

        private fun checkName(schema: RebarItemSchema) {
            // Adventure is a perfect API with absolutely no problems whatsoever.
            val name = schema.getOriginalTemplate().getData(DataComponentTypes.ITEM_NAME) as? TranslatableComponent

            var isNameValid = true
            if (name == null || name.key() != ItemStackBuilder.nameKey(schema.key)) {
                Rebar.logger.warning("Item ${schema.key}'s name is not the item's translation key; check your item uses ItemStackBuilder.rebar(...)")
                isNameValid = false
            }

            if (isNameValid) {
                val translator = schema.addon.translator
                for (locale in schema.addon.translator.languages) {
                    if (!translator.canTranslateExact(name!!.key(), locale)) {
                        Rebar.logger.warning(
                            "${schema.key.namespace} is missing a name translation key for item ${schema.key} (locale: ${locale.displayName} | expected translation key: ${
                                ItemStackBuilder.nameKey(
                                    schema.key
                                )
                            })"
                        )
                    }
                }
            }
        }

        private fun register(schema: RebarItemSchema): RebarItemRegistrationContext {
            if (schema.key !in nameWarningsSuppressed) {
                checkName(schema)
            }
            RebarRegistry.ITEMS.register(schema)

            if (!Rebar.loading) {
                // pre-merge configs and check for constructor errors
                schema.createNewRebarItem()
            }

            return RebarItemRegistrationContext.of(schema)
        }

        @JvmStatic
        fun register(itemClass: Class<out RebarItem>, template: ItemStack) =
            register(RebarItemSchema(itemClass, template))

        inline fun <reified T: RebarItem> register(template: ItemStack) =
            register(T::class.java, template)

        private fun load(stack: ItemStack, schema: RebarItemSchema): RebarItem {
            val item = schema.itemClass.cast(schema.loadConstructor.invoke(stack))
            item.postDeserialize()
            return item
        }

        /**
         * Gets a RebarItem from an [ItemStack] if the item is a Rebar item
         * Returns null if the [ItemStack] is not a Rebar item
         *
         * If you only want [RebarItem]s of a specific type, use the class specific method for better performance,
         * it will check the underlying [RebarItemSchema.itemClass] *before* it constructs the [RebarItem]
         * instead of constructing the [RebarItem] and then *after* checking its type.
         */
        @JvmStatic
        @Contract("null -> null")
        fun fromStack(stack: ItemStack?): RebarItem? {
            contract { returnsNotNull() implies (stack != null) }
            val schema = RebarItemSchema.fromStack(stack) ?: return null
            return load(stack, schema)
        }

        /**
         * Converts a regular [ItemStack] to a [RebarItem] of class [clazz]
         * Returns null if the [ItemStack] is not a Rebar item or is not of the specified [clazz]
         */
        @JvmStatic
        @Contract("null -> null")
        @Suppress("UNCHECKED_CAST")
        fun <T> fromStack(stack: ItemStack?, clazz: Class<T>): T? {
            contract { returnsNotNull() implies (stack != null) }
            val schema = RebarItemSchema.fromStack(stack) ?: return null
            if (!schema.isType(clazz)) return null
            return load(stack, schema) as T?
        }
        /**
         * Converts a regular [ItemStack] to a [RebarItem] of class [T]
         * Returns null if the [ItemStack] is not a Rebar item or is not of the specified class
         */
        @JvmSynthetic
        inline fun <reified T> fromStack(stack: ItemStack?): T? {
            contract { returnsNotNull() implies (stack != null) }
            return fromStack(stack, T::class.java)
        }

        /**
         * Checks if [stack] is a Rebar item.
         */
        @JvmStatic
        @Contract("null -> false")
        fun isRebarItem(stack: ItemStack?): Boolean {
            contract { returns(true) implies (stack != null) }
            return stack != null && stack.persistentDataContainer.has(RebarItemSchema.rebarItemKeyKey)
        }

        /**
         * Checks if [stack] is a Rebar item castable to [clazz].
         */
        @JvmStatic
        @Contract("null, _ -> false")
        fun isRebarItem(stack: ItemStack?, clazz: Class<*>): Boolean {
            contract { returns(true) implies (stack != null) }
            val schema = RebarItemSchema.fromStack(stack) ?: return false
            return schema.isType(clazz)
        }

        /**
         * Checks if [stack] is a Rebar item castable to [T].
         */
        @JvmSynthetic
        @JvmName("isRebarItemReified")
        inline fun <reified T> isRebarItem(stack: ItemStack?): Boolean {
            contract { returns(true) implies (stack != null) }
            return isRebarItem(stack, T::class.java)
        }

        /**
         * Checks if [stack] is a Rebar item with the id [key].
         */
        @JvmStatic
        @Contract("null -> false")
        fun isRebarItem(stack: ItemStack?, key: NamespacedKey): Boolean {
            val schema = RebarItemSchema.fromStack(stack) ?: return false
            return schema.key == key
        }

        /**
        * Checks if [stack] is a Rebar item with schema [schema].
        */
        @JvmStatic
        @Contract("null -> false")
        fun isRebarItem(stack: ItemStack?, schema: RebarItemSchema): Boolean {
            val otherSchema = RebarItemSchema.fromStack(stack) ?: return false
            return otherSchema === schema
        }

        /**
         * Checks if [stack] is a Rebar item but not castable to [clazz].
         */
        @JvmStatic
        @Contract("null -> false")
        fun isRebarItemAndIsNot(stack: ItemStack?, clazz: Class<*>): Boolean {
            val schema = RebarItemSchema.fromStack(stack) ?: return false
            return !schema.isType(clazz)
        }

        /**
         * Checks if [stack] is a Rebar item but not with the id [key].
         */
        @JvmStatic
        @Contract("null -> false")
        fun isRebarItemAndIsNot(stack: ItemStack?, key: NamespacedKey): Boolean {
            val schema = RebarItemSchema.fromStack(stack) ?: return false
            return schema.key != key
        }

        /**
         * Checks if [stack] is a Rebar item but not with the schema [schema].
         */
        @JvmStatic
        @Contract("null -> false")
        fun isRebarItemAndIsNot(stack: ItemStack?, schema: RebarItemSchema): Boolean {
            val otherSchema = RebarItemSchema.fromStack(stack) ?: return false
            return otherSchema !== schema
        }

        /**
         * Suppresses warnings about missing/incorrect translation keys for the item name and lore
         * for the given item key
         */
        @JvmStatic
        fun suppressNameWarnings(key: NamespacedKey) {
            nameWarningsSuppressed.add(key)
        }
    }
}
