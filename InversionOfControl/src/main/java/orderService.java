import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework ...
@Component
public class orderService {
    public PaymentServices paymentServices;
    public void placeOrder(@Qualifier("upi") PaymentServices paymentServices)
    {
  this.paymentServices = paymentServices;
    }
    {
        System.out.println("Order Placed");
    }
    // Constructor Injection
    //@Autowired
    //public OrderService(PaymentService paymentservice) {
    // this.paymentservice = paymentservice;
    //}
    //Setter Injection
    //@Autowired


}
