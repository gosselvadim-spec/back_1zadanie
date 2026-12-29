#!/bin/bash

BASE_URL="http://localhost:8080"
ALICE="alice:secret"
BOB="bob:secret"
ADMIN="admin:admin123"

# регистрация
curl -s -X POST "$BASE_URL/auth/register" -H "Content-Type: application/json" -d '{"username":"alice","password":"secret"}'; echo
curl -s -X POST "$BASE_URL/auth/register" -H "Content-Type: application/json" -d '{"username":"bob","password":"secret"}'; echo

# повторная регистрация (409)
curl -s -o /tmp/r.out -w "%{http_code}\n" -X POST "$BASE_URL/auth/register" -H "Content-Type: application/json" -d '{"username":"alice","password":"secret"}'; cat /tmp/r.out; echo

# пустой логин/пароль (400)
curl -s -o /tmp/r.out -w "%{http_code}\n" -X POST "$BASE_URL/auth/register" -H "Content-Type: application/json" -d '{"username":"","password":""}'; cat /tmp/r.out; echo

# вход без логина (401)
curl -s -i "$BASE_URL/auth/login" | head -n 1

# вход с логином (200)
curl -s -o /tmp/r.out -w "%{http_code}\n" -u "$ALICE" "$BASE_URL/auth/login"; cat /tmp/r.out; echo

# создание повара
CHEF_JSON=$(curl -s -u "$ALICE" -X POST "$BASE_URL/chefs" -H "Content-Type: application/json" -d '{"name":"Иван","type":"medium"}')
echo "$CHEF_JSON"
CHEF_ID=$(echo "$CHEF_JSON" | grep -o '"id":"[^"]*' | cut -d'"' -f4)

# без name (400)
curl -s -o /tmp/r.out -w "%{http_code}\n" -u "$ALICE" -X POST "$BASE_URL/chefs" -H "Content-Type: application/json" -d '{"type":"medium"}'; cat /tmp/r.out; echo

# неверный type (400)
curl -s -o /tmp/r.out -w "%{http_code}\n" -u "$ALICE" -X POST "$BASE_URL/chefs" -H "Content-Type: application/json" -d '{"name":"Вася","type":"boss"}'; cat /tmp/r.out; echo

# создание блюда
DISH_JSON=$(curl -s -u "$ALICE" -X POST "$BASE_URL/dishes" -H "Content-Type: application/json" -d "{\"name\":\"Борщ\",\"chefId\":\"$CHEF_ID\"}")
echo "$DISH_JSON"
DISH_ID=$(echo "$DISH_JSON" | grep -o '"id":"[^"]*' | cut -d'"' -f4)

# cook
curl -s -u "$ALICE" -X POST "$BASE_URL/dishes/$DISH_ID/cook"; echo

# повторный cook (409)
curl -s -o /tmp/r.out -w "%{http_code}\n" -u "$ALICE" -X POST "$BASE_URL/dishes/$DISH_ID/cook"; cat /tmp/r.out; echo

# переименование
curl -s -u "$ALICE" -X PUT "$BASE_URL/dishes/$DISH_ID" -H "Content-Type: application/json" -d '{"name":"Суп Борщ"}'; echo

# bob не видит чужих поваров
curl -s -u "$BOB" "$BASE_URL/chefs"; echo

# bob не может удалить чужого повара (400)
curl -s -o /tmp/r.out -w "%{http_code}\n" -u "$BOB" -X DELETE "$BASE_URL/chefs/$CHEF_ID"; cat /tmp/r.out; echo

# alice всё ещё видит своего повара
curl -s -u "$ALICE" "$BASE_URL/chefs"; echo

# без логина (401)
curl -s -i "$BASE_URL/chefs" | head -n 1

# bob на админку (403)
curl -s -o /tmp/r.out -w "%{http_code}\n" -u "$BOB" "$BASE_URL/admin/users"; cat /tmp/r.out; echo

# админ видит пользователей (200, без password)
curl -s -u "$ADMIN" "$BASE_URL/admin/users"; echo

# bob пытается удалить пользователя через админку (403)
curl -s -o /tmp/r.out -w "%{http_code}\n" -u "$BOB" -X DELETE "$BASE_URL/admin/users/1"; cat /tmp/r.out; echo

# админ пытается удалить себя (409)
ADMIN_ID=$(curl -s -u "$ADMIN" "$BASE_URL/admin/users" | grep -o '"username":"admin","role":"ADMIN","id":[0-9]*' | grep -o '"id":[0-9]*' | cut -d':' -f2)
curl -s -o /tmp/r.out -w "%{http_code}\n" -u "$ADMIN" -X DELETE "$BASE_URL/admin/users/$ADMIN_ID"; cat /tmp/r.out; echo

# повара нельзя удалить, пока у него есть блюдо (409)
curl -s -o /tmp/r.out -w "%{http_code}\n" -u "$ALICE" -X DELETE "$BASE_URL/chefs/$CHEF_ID"; cat /tmp/r.out; echo
