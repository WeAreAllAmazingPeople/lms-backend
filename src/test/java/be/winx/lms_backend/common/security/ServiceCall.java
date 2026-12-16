package be.winx.lms_backend.common.security;

/**
 * One call of a service method, as a row of a guards test table.
 *
 * @param <S> the service under test
 */
@FunctionalInterface
public interface ServiceCall<S> {

    void invoke(S service) throws Throwable;
}
