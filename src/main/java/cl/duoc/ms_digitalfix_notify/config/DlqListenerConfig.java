package cl.duoc.ms_digitalfix_notify.config;

import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.SimpleMessageConverter;
// Spring Boot 4 movio los configurers de autoconfigure.amqp a amqp.autoconfigure.
import org.springframework.boot.amqp.autoconfigure.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Contenedor propio para las colas de mensajes muertos.
 *
 * Los consumidores de dominio reciben un tipo concreto, asi que el
 * TypePrecedence.INFERRED de RabbitSerializationConfig basta: el convertidor
 * usa el tipo del parametro e ignora la cabecera __TypeId__.
 *
 * El DlqMonitor es distinto. Recibe el Message crudo, porque su trabajo es
 * registrar lo que llego sea lo que sea. Al no haber tipo que inferir, el
 * convertidor JSON cae de vuelta en la cabecera, intenta cargar la clase
 * Envelope del servicio que publico -que no existe en este servicio- y lanza
 * MessageConversionException antes de que el metodo llegue a ejecutarse. Con
 * ACK manual eso significa que nadie confirma el mensaje y se queda en
 * Unacked para siempre.
 *
 * El arreglo es no deserializar: SimpleMessageConverter devuelve los bytes
 * tal cual para contentType application/json, sin cargar ninguna clase. Un
 * monitor de mensajes muertos no puede depender de poder interpretarlos,
 * porque un mensaje bien puede estar muerto justamente por no ser
 * interpretable.
 *
 * El resto de la configuracion -ACK manual, prefetch, concurrencia- la aplica
 * el configurer a partir del application.yaml, igual que en los demas
 * consumidores.
 */
@Configuration
public class DlqListenerConfig {

    @Bean
    public SimpleRabbitListenerContainerFactory dlqContainerFactory(
            ConnectionFactory connectionFactory,
            SimpleRabbitListenerContainerFactoryConfigurer configurer) {

        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        configurer.configure(factory, connectionFactory);

        // Despues del configure, para que gane sobre el convertidor JSON.
        factory.setMessageConverter(new SimpleMessageConverter());

        return factory;
    }
}
