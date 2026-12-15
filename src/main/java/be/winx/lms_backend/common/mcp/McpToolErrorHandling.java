package be.winx.lms_backend.common.mcp;

import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpError;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.context.McpSyncRequestContext;
import org.springframework.ai.mcp.annotation.method.tool.AbstractSyncMcpToolMethodCallback;
import org.springframework.ai.mcp.annotation.method.tool.ReturnMode;
import org.springframework.ai.mcp.server.common.autoconfigure.annotations.McpServerAnnotationScannerAutoConfiguration.ServerMcpAnnotatedBeans;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;
import org.springframework.util.StringUtils;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Method;
import java.lang.reflect.UndeclaredThrowableException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Gives every {@code @McpTool} our error format.
 * <p>
 * Spring AI turns an exception thrown by a tool into an error result whose text is the raw exception message
 * plus the message of its root cause, so internal details would reach the AI assistant. It offers no setting
 * for this; the only hook is overriding {@code createSyncErrorResult} in its tool callback. So this post-processor
 * takes the tool list Spring AI builds from the {@code @McpTool} methods and swaps each tool's callback for
 * {@link ErrorTranslatingToolCallback}, which formats errors with {@link McpErrorTranslator} as a JSON list of
 * {@code ErrorResponse}, the same shape as the REST API. Tool names, descriptions and schemas stay Spring AI's.
 * <p>
 * Tools need nothing for this: throw the usual exceptions (or let the service throw them).
 */
@Component
public class McpToolErrorHandling implements BeanPostProcessor {

    // ObjectProviders, so these beans are only looked up when the tool list is built, not while
    // post-processors are being registered.
    private final ObjectProvider<ServerMcpAnnotatedBeans> annotatedBeans;
    private final ObjectProvider<McpErrorTranslator> errorTranslator;
    private final ObjectProvider<JsonMapper> jsonMapper;

    public McpToolErrorHandling(ObjectProvider<ServerMcpAnnotatedBeans> annotatedBeans,
                                ObjectProvider<McpErrorTranslator> errorTranslator,
                                ObjectProvider<JsonMapper> jsonMapper) {
        this.annotatedBeans = annotatedBeans;
        this.errorTranslator = errorTranslator;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (!(bean instanceof List<?> list) || list.isEmpty()
                || !list.stream().allMatch(SyncToolSpecification.class::isInstance)) {
            return bean;
        }
        Map<String, ToolMethod> toolMethods = findToolMethods();
        return list.stream()
                .map(SyncToolSpecification.class::cast)
                .map(spec -> withErrorTranslation(spec, toolMethods.get(spec.tool().name())))
                .toList();
    }

    private SyncToolSpecification withErrorTranslation(SyncToolSpecification spec, ToolMethod toolMethod) {
        if (toolMethod == null) {
            return spec;
        }
        return SyncToolSpecification.builder()
                .tool(spec.tool())
                .callHandler(new ErrorTranslatingToolCallback(returnModeOf(spec, toolMethod.method()),
                        toolMethod.method(), toolMethod.bean(), this::errorText))
                .build();
    }

    private String errorText(Exception exception) {
        return jsonMapper.getObject().writeValueAsString(errorTranslator.getObject().toErrors(exception));
    }

    /**
     * The {@code @McpTool} methods by tool name, found the same way Spring AI finds them.
     */
    private Map<String, ToolMethod> findToolMethods() {
        Map<String, ToolMethod> toolMethods = new HashMap<>();
        for (Object bean : annotatedBeans.getObject().getBeansByAnnotation(McpTool.class)) {
            Class<?> beanClass = AopUtils.isAopProxy(bean) ? AopUtils.getTargetClass(bean) : bean.getClass();
            for (Method method : ReflectionUtils.getUniqueDeclaredMethods(beanClass)) {
                McpTool annotation = method.getAnnotation(McpTool.class);
                if (annotation != null) {
                    String name = StringUtils.hasText(annotation.name()) ? annotation.name() : method.getName();
                    toolMethods.put(name, new ToolMethod(bean, method));
                }
            }
        }
        return toolMethods;
    }

    /**
     * The same choice Spring AI makes when it builds the tool: structured output when the tool has an output
     * schema, otherwise text (or nothing for a void method).
     */
    private static ReturnMode returnModeOf(SyncToolSpecification spec, Method method) {
        if (spec.tool().outputSchema() != null) {
            return ReturnMode.STRUCTURED;
        }
        return method.getReturnType() == void.class ? ReturnMode.VOID : ReturnMode.TEXT;
    }

    private record ToolMethod(Object bean, Method method) {
    }

    /**
     * Spring AI's callback for stateless tools, with our error text instead of the raw exception messages.
     * <p>
     * Spring AI's own {@code SyncStatelessMcpToolMethodCallback} is final, so this extends its parent and mirrors
     * its few lines ({@link #apply} and the three context methods). Building the arguments, calling the method and
     * mapping the result stay in the parent. Check this class when upgrading Spring AI.
     */
    private static final class ErrorTranslatingToolCallback
            extends AbstractSyncMcpToolMethodCallback<McpTransportContext, McpSyncRequestContext>
            implements BiFunction<McpTransportContext, CallToolRequest, CallToolResult> {

        private final Function<Exception, String> errorText;

        private ErrorTranslatingToolCallback(ReturnMode returnMode, Method method, Object bean,
                                             Function<Exception, String> errorText) {
            super(returnMode, method, bean);
            this.errorText = errorText;
        }

        @Override
        public CallToolResult apply(McpTransportContext context, CallToolRequest request) {
            validateSyncRequest(request);
            try {
                Object[] arguments = buildMethodArguments(context, request.arguments(), request);
                return processResult(callMethod(arguments));
            }
            catch (UndeclaredThrowableException | McpError e) {
                // Not tool errors: protocol-level failures that must reach the MCP layer, as in Spring AI.
                throw e;
            }
            catch (RuntimeException e) {
                return createSyncErrorResult(e);
            }
        }

        @Override
        protected boolean isExchangeOrContextType(Class<?> paramType) {
            return McpTransportContext.class.isAssignableFrom(paramType)
                    || McpSyncRequestContext.class.isAssignableFrom(paramType);
        }

        @Override
        protected McpSyncRequestContext createRequestContext(McpTransportContext context, CallToolRequest request) {
            throw new UnsupportedOperationException("Stateless tool methods do not support McpSyncRequestContext parameter.");
        }

        @Override
        protected McpTransportContext resolveTransportContext(McpTransportContext context) {
            return context;
        }

        @Override
        protected CallToolResult createSyncErrorResult(Exception exception) {
            return CallToolResult.builder()
                    .isError(true)
                    .addTextContent(errorText.apply(exception))
                    .build();
        }
    }
}
