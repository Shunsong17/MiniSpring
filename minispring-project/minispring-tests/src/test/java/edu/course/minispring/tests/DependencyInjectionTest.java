package edu.course.minispring.tests;

import edu.course.minispring.MiniApplicationContext;
import edu.course.minispring.ScopeType;
import edu.course.minispring.exception.AmbiguousBeanException;
import edu.course.minispring.exception.DependencyTypeMismatchException;
import edu.course.minispring.exception.NoSuchBeanException;
import edu.course.minispring.tests.fixture.AmbiguousConsumer;
import edu.course.minispring.tests.fixture.EmailNotifier;
import edu.course.minispring.tests.fixture.GreetingService;
import edu.course.minispring.tests.fixture.InMemoryRepository;
import edu.course.minispring.tests.fixture.MissingQualifierConsumer;
import edu.course.minispring.tests.fixture.Notifier;
import edu.course.minispring.tests.fixture.QualifiedConsumer;
import edu.course.minispring.tests.fixture.ReportService;
import edu.course.minispring.tests.fixture.SmsNotifier;
import edu.course.minispring.tests.fixture.WrongQualifierConsumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T04—T06：构造器依赖解析、同类型多候选的歧义、@Qualifier 精确选择。
 *
 * <p>三条规则分别对应任务书 4.2 的三句话：“按类型查找候选”“多候选必须依靠 @Qualifier”
 * “名字匹配但类型不兼容须报错”。这里刻意让“缺失”“歧义”“类型不兼容”三种失败产生
 * 三种不同的异常与消息，保证排错时能一眼定位。</p>
 */
@DisplayName("T04—T06 构造器依赖注入与 @Qualifier")
class DependencyInjectionTest {

    private MiniApplicationContext context;

    @BeforeEach
    void setUp() {
        context = new MiniApplicationContext();
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    @DisplayName("T04 构造器依赖正确解析，singleton 依赖按规则复用")
    void t04_constructorDependencyResolvedAndSingletonReused() {
        context.register("repository", InMemoryRepository.class, ScopeType.SINGLETON);
        context.register("reportService", ReportService.class, ScopeType.SINGLETON);
        context.start();

        ReportService service = context.getBean(ReportService.class);

        assertNotNull(service.repository(), "缺失依赖不能被注入 null");
        assertEquals("report over in-memory", service.describe());
        assertSame(context.getBean("repository"), service.repository(),
                "singleton 依赖应复用同一个对外对象");
        assertSame(service, context.getBean("reportService"), "singleton 自身也应复用");
    }

    @Test
    @DisplayName("T05 两个同类型候选且无 @Qualifier 时报歧义")
    void t05_ambiguousCandidatesWithoutQualifier() {
        context.register("emailNotifier", EmailNotifier.class, ScopeType.SINGLETON);
        context.register("smsNotifier", SmsNotifier.class, ScopeType.SINGLETON);
        context.register("consumer", AmbiguousConsumer.class, ScopeType.SINGLETON);
        context.start();

        AmbiguousBeanException exception =
                assertThrows(AmbiguousBeanException.class, () -> context.getBean("consumer"));

        String message = exception.getMessage();
        assertTrue(message.contains("emailNotifier"), "歧义消息应列出全部候选：" + message);
        assertTrue(message.contains("smsNotifier"), "歧义消息应列出全部候选：" + message);
        assertTrue(message.contains("@Qualifier"), "歧义消息应提示修正方式：" + message);

        assertThrows(AmbiguousBeanException.class, () -> context.getBean(Notifier.class),
                "直接按接口类型获取同样应报歧义，而不是随意挑一个");
    }

    @Test
    @DisplayName("T06 @Qualifier 指定名称成功注入")
    void t06_qualifierSelectsExactCandidate() {
        context.register("emailNotifier", EmailNotifier.class, ScopeType.SINGLETON);
        context.register("smsNotifier", SmsNotifier.class, ScopeType.SINGLETON);
        context.register("qualifiedConsumer", QualifiedConsumer.class, ScopeType.SINGLETON);
        context.start();

        QualifiedConsumer consumer = context.getBean(QualifiedConsumer.class);

        assertEquals("sms", consumer.notifier().channel());
        assertSame(context.getBean("smsNotifier"), consumer.notifier());
    }

    @Test
    @DisplayName("T06 @Qualifier 指向未注册名称时报缺失，并列出已注册名称")
    void t06_qualifierWithUnknownNameReportsMissing() {
        context.register("emailNotifier", EmailNotifier.class, ScopeType.SINGLETON);
        context.register("broken", MissingQualifierConsumer.class, ScopeType.SINGLETON);
        context.start();

        NoSuchBeanException exception =
                assertThrows(NoSuchBeanException.class, () -> context.getBean("broken"));

        assertTrue(exception.getMessage().contains("missingNotifier"), exception.getMessage());
        assertTrue(exception.getMessage().contains("emailNotifier"),
                "缺失消息应给出当前已注册名称，便于排查拼写：" + exception.getMessage());
    }

    @Test
    @DisplayName("T06 @Qualifier 指向存在但类型不兼容的 Bean 时报类型错误")
    void t06_qualifierWithIncompatibleTypeReportsTypeMismatch() {
        context.register("greeting", GreetingService.class, ScopeType.SINGLETON);
        context.register("broken", WrongQualifierConsumer.class, ScopeType.SINGLETON);
        context.start();

        DependencyTypeMismatchException exception =
                assertThrows(DependencyTypeMismatchException.class, () -> context.getBean("broken"));

        assertTrue(exception.getMessage().contains("greeting"), exception.getMessage());
        assertTrue(exception.getMessage().contains("不兼容"), exception.getMessage());
    }
}
