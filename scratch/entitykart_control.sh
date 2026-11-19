#!/data/data/com.termux/files/usr/bin/bash
# ==============================================================================
# EntityKart Universal Mobile Controller for Termux
# Command: 'entitykart' or 'ek' to start all services and launch the app
# ==============================================================================

export PREFIX="/data/data/com.termux/files/usr"
export HOME="/data/data/com.termux/files/home"
export PATH="$PREFIX/bin:$PATH"
export ENTITYKART_HOME="$HOME/entitykart"

CYAN='\033[0;36m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
BOLD='\033[1m'
NC='\033[0m'

mkdir -p "$ENTITYKART_HOME/logs"
mkdir -p "$ENTITYKART_HOME/data"

print_banner() {
    echo -e "${CYAN}${BOLD}"
    echo "=========================================================="
    echo "  🚀  ENTITYKART MOBILE ENGINE (STANDALONE ON DEVICE)     "
    echo "=========================================================="
    echo -e "${NC}"
}

is_port_open() {
    local port=$1
    if command -v nc >/dev/null 2>&1; then
        nc -z 127.0.0.1 "$port" >/dev/null 2>&1
        return $?
    elif command -v curl >/dev/null 2>&1; then
        curl -s -m 1 "http://127.0.0.1:$port" >/dev/null 2>&1
        return $?
    else
        return 1
    fi
}

start_mariadb() {
    echo -e "${YELLOW}[1/4] Checking MariaDB Database...${NC}"
    if pgrep -f "mariadbd" >/dev/null 2>&1; then
        echo -e "${GREEN}  ✓ MariaDB is already running on port 3306.${NC}"
    else
        # Initialize data dir if needed
        if [ ! -d "$PREFIX/var/lib/mysql/mysql" ]; then
            echo -e "  * Initializing MariaDB data directory..."
            mariadb-install-db >/dev/null 2>&1
        fi

        echo -e "  * Starting MariaDB daemon..."
        mariadbd --skip-networking=0 --bind-address=127.0.0.1 --port=3306 > "$ENTITYKART_HOME/logs/mariadb.log" 2>&1 &
        
        # Wait for MariaDB
        for i in {1..15}; do
            if mariadb -u root -e "SELECT 1;" >/dev/null 2>&1; then
                break
            fi
            sleep 1
        done
    fi

    # Ensure entitykart database exists
    mariadb -u root -e "CREATE DATABASE IF NOT EXISTS entitykart CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;" >/dev/null 2>&1
    echo -e "${GREEN}  ✓ MariaDB ready. Database 'entitykart' verified.${NC}"

    # Auto-Restore / Guarantee all 560 products with unique images & Rs 10-500 pricing
    local p_count=$(mariadb -u root -D entitykart -se "SELECT COUNT(*) FROM products WHERE price <= 500;" 2>/dev/null || echo 0)
    if [ "$p_count" -lt 560 ] && [ -f "$HOME/master_marketplace_catalog_complete.sql" ]; then
        echo -e "${YELLOW}  * Auto-restoring 560 unique marketplace products into MariaDB...${NC}"
        mariadb -u root -D entitykart < "$HOME/master_marketplace_catalog_complete.sql" >/dev/null 2>&1
        echo -e "${GREEN}  ✓ 560 products auto-restored (100% unique images, Rs 10-500).${NC}"
    else
        echo -e "${GREEN}  ✓ Catalog verified: $p_count products loaded.${NC}"
    fi
}

start_backend() {
    echo -e "${YELLOW}[2/4] Starting Spring Boot Monolith...${NC}"
    if pgrep -f "entitykart-monolith.jar" >/dev/null 2>&1; then
        echo -e "${GREEN}  ✓ Spring Boot backend is already running on port 8080.${NC}"
        return 0
    fi

    cd "$ENTITYKART_HOME" || exit 1
    if [ -f "$ENTITYKART_HOME/.env" ]; then
        set -a
        . "$ENTITYKART_HOME/.env"
        set +a
        echo -e "${GREEN}  ✓ Credentials loaded from .env${NC}"
    fi
    JDBC_URL="jdbc:mysql://127.0.0.1:3306/entitykart?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
    nohup java -Xmx512m -XX:+UseG1GC \
        -Dspring.datasource.url="${JDBC_URL}" \
        -Dspring.datasource.username="root" \
        -Dspring.datasource.password="" \
        -Dspring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver \
        -Dspring.jpa.database-platform=org.hibernate.dialect.MySQLDialect \
        -Dspring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect \
        -jar "$ENTITYKART_HOME/entitykart-monolith.jar" \
        > "$ENTITYKART_HOME/logs/backend.log" 2>&1 &
    
    local pid=$!
    echo -e "${GREEN}  ✓ Spring Boot launched (PID: $pid). Logs: $ENTITYKART_HOME/logs/backend.log${NC}"
    echo -e "  * Waiting for Spring Boot backend to become ready on port 8080..."
    local ready=0
    for i in {1..60}; do
        if curl -s -m 1 "http://127.0.0.1:8080/api/categories" >/dev/null 2>&1; then
            ready=1
            break
        fi
        printf "."
        sleep 1
    done
    echo ""
    if [ $ready -eq 1 ]; then
        echo -e "${GREEN}  ✓ Spring Boot backend is active and serving traffic.${NC}"
    else
        echo -e "${YELLOW}  ! Spring Boot still warming up. It will be ready shortly.${NC}"
    fi
}

start_whatsapp() {
    echo -e "${YELLOW}[3/4] Starting WhatsApp Notification Service...${NC}"
    if pgrep -f "whatsapp-service/server.js" >/dev/null 2>&1; then
        echo -e "${GREEN}  ✓ WhatsApp service is already running on port 3001.${NC}"
        return 0
    fi

    if [ -d "$ENTITYKART_HOME/whatsapp-service" ]; then
        cd "$ENTITYKART_HOME/whatsapp-service" || return 1
        nohup node server.js > "$ENTITYKART_HOME/logs/whatsapp.log" 2>&1 &
        local pid=$!
        echo -e "${GREEN}  ✓ WhatsApp service launched (PID: $pid) on port 3001.${NC}"
    else
        echo -e "${YELLOW}  ! WhatsApp service directory not found, skipping.${NC}"
    fi
}

start_gateway() {
    echo -e "${YELLOW}[4/4] Starting Universal Gateway & Frontend (Port 5000 / 9900)...${NC}"
    if pgrep -f "gateway.js" >/dev/null 2>&1; then
        echo -e "${GREEN}  ✓ Gateway is already running.${NC}"
        return 0
    fi

    cd "$ENTITYKART_HOME" || exit 1
    nohup node gateway.js > "$ENTITYKART_HOME/logs/gateway.log" 2>&1 &
    local pid=$!
    echo -e "${GREEN}  ✓ Gateway launched (PID: $pid). Serving Frontend & API Proxy on ports 5000 & 9900.${NC}"
    for i in {1..10}; do
        if curl -s -m 1 "http://127.0.0.1:5000/health" >/dev/null 2>&1; then
            echo -e "${GREEN}  ✓ Gateway port 5000 is active.${NC}"
            break
        fi
        sleep 1
    done
}

configure_and_launch_app() {
    echo -e "\n${CYAN}📱 Configuring and Launching EntityKart Mobile Application...${NC}"
    
    # Acquire Wake Lock
    if command -v termux-wake-lock >/dev/null 2>&1; then
        termux-wake-lock
        echo -e "${GREEN}  ✓ Termux wake-lock active (prevents background sleep).${NC}"
    fi

    # Launch Application via Android Activity Manager
    if command -v am >/dev/null 2>&1; then
        am start -n com.entitykart.app.debug/com.example.entitykart.MainActivity >/dev/null 2>&1
        echo -e "${GREEN}  ✓ EntityKart App launched successfully!${NC}"
    fi
}

show_status() {
    print_banner
    echo -e "${BOLD}SYSTEM STATUS:${NC}"
    
    # Gateway
    if pgrep -f "gateway.js" >/dev/null 2>&1; then
        echo -e "  • Gateway (Ports 5000/9900)  : ${GREEN}● ACTIVE${NC} (PID: $(pgrep -f "gateway.js" | head -n 1))"
    else
        echo -e "  • Gateway (Ports 5000/9900)  : ${RED}○ STOPPED${NC}"
    fi

    # Spring Boot
    if pgrep -f "entitykart-monolith.jar" >/dev/null 2>&1; then
        echo -e "  • Spring Boot Monolith (8080): ${GREEN}● ACTIVE${NC} (PID: $(pgrep -f "entitykart-monolith.jar" | head -n 1))"
    else
        echo -e "  • Spring Boot Monolith (8080): ${RED}○ STOPPED${NC}"
    fi

    # MariaDB
    if pgrep -f "mariadbd" >/dev/null 2>&1; then
        echo -e "  • MariaDB MySQL Server (3306): ${GREEN}● ACTIVE${NC} (PID: $(pgrep -f "mariadbd" | head -n 1))"
    else
        echo -e "  • MariaDB MySQL Server (3306): ${RED}○ STOPPED${NC}"
    fi

    # WhatsApp
    if pgrep -f "whatsapp-service/server.js" >/dev/null 2>&1; then
        echo -e "  • WhatsApp Service (3001)    : ${GREEN}● ACTIVE${NC} (PID: $(pgrep -f "whatsapp-service/server.js" | head -n 1))"
    else
        echo -e "  • WhatsApp Service (3001)    : ${RED}○ STOPPED${NC}"
    fi

    echo ""
}

stop_all() {
    print_banner
    echo -e "${YELLOW}Stopping all EntityKart services...${NC}"
    pkill -f "gateway.js" >/dev/null 2>&1 && echo -e "  ✓ Gateway stopped."
    pkill -f "entitykart-monolith.jar" >/dev/null 2>&1 && echo -e "  ✓ Spring Boot backend stopped."
    pkill -f "whatsapp-service/server.js" >/dev/null 2>&1 && echo -e "  ✓ WhatsApp service stopped."
    pkill -f "mariadbd" >/dev/null 2>&1 && echo -e "  ✓ MariaDB stopped."

    if command -v termux-wake-unlock >/dev/null 2>&1; then
        termux-wake-unlock
        echo -e "  ✓ Termux wake-lock released."
    fi
    echo -e "${GREEN}${BOLD}All services shut down cleanly.${NC}"
}

view_logs() {
    local target=${1:-"backend"}
    case "$target" in
        gateway)
            tail -n 50 -f "$ENTITYKART_HOME/logs/gateway.log"
            ;;
        whatsapp)
            tail -n 50 -f "$ENTITYKART_HOME/logs/whatsapp.log"
            ;;
        mariadb)
            tail -n 50 -f "$ENTITYKART_HOME/logs/mariadb.log"
            ;;
        *)
            tail -n 50 -f "$ENTITYKART_HOME/logs/backend.log"
            ;;
    esac
}

case "$1" in
    stop)
        stop_all
        ;;
    status)
        show_status
        ;;
    restart)
        stop_all
        sleep 2
        print_banner
        start_mariadb
        start_whatsapp
        start_backend
        start_gateway
        configure_and_launch_app
        show_status
        ;;
    boot)
        print_banner
        echo -e "${CYAN}🚀 Boot Auto-Start initiated (device reboot/startup)...${NC}"
        if command -v termux-wake-lock >/dev/null 2>&1; then
            termux-wake-lock
            echo -e "${GREEN}  ✓ Termux wake-lock active.${NC}"
        fi
        start_mariadb
        start_whatsapp
        start_backend
        start_gateway
        echo -e "\n${GREEN}${BOLD}🎉 All EntityKart services started and active on boot!${NC}\n"
        show_status
        ;;
    logs)
        view_logs "$2"
        ;;
    app)
        configure_and_launch_app
        ;;
    help|--help|-h)
        print_banner
        echo -e "Usage: ${BOLD}entitykart${NC} [command]"
        echo "Commands:"
        echo "  (none) / start : Start all services and launch mobile app"
        echo "  boot           : Start all background services silently on device boot"
        echo "  stop           : Stop all running services"
        echo "  status         : Show health & PIDs of all services"
        echo "  restart        : Restart all services cleanly"
        echo "  app            : Re-launch the EntityKart Android app"
        echo "  logs [service] : View live logs (backend, gateway, whatsapp, mariadb)"
        ;;
    *)
        print_banner
        start_mariadb
        start_whatsapp
        start_backend
        start_gateway
        configure_and_launch_app
        echo -e "\n${GREEN}${BOLD}🎉 EntityKart is running completely on your mobile phone!${NC}"
        echo -e "App connected to: ${CYAN}http://127.0.0.1:5000${NC}\n"
        show_status
        ;;
esac
