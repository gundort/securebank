package za.co.securebank.securebank.security;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import za.co.securebank.securebank.customer.Customer;
import za.co.securebank.securebank.customer.CustomerRepository;

import java.util.List;

@Service
public class CustomerUserDetailsService implements UserDetailsService {

    private final CustomerRepository customers;

    public CustomerUserDetailsService(CustomerRepository customers) {
        this.customers = customers;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Customer c = customers.findByEmail(email.toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
        return User.withUsername(c.getEmail())
                .password(c.getPasswordHash())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + c.getRole().name())))
                .build();
    }
}
