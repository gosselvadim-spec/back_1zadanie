# регистрация
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"secret"}'

# вход
curl -u alice:secret http://localhost:8080/auth/login

curl -u alice:secret http://localhost:8080/dishes