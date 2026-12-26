#!/bin/sh
            echo DEBIAN package for 7.00
            rm -r -f /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package
            mkdir /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package
            echo Copy debian-package structure
            cp -R /xDev/oStorybook/oStorybook7/oStorybook7/deployment/linux/debian/DEBIAN /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package
            cp -R /xDev/oStorybook/oStorybook7/oStorybook7/deployment/linux/debian/usr /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package
            sed -i -e "s/@@version@@/7.00/g" /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package/DEBIAN/control
            sed -i -e "s/@@version@@/7.00/g" /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package/usr/share/applications/ostorybook.desktop
            sed -i -e "s/(version)/(7.00)/g" /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package/usr/share/doc/ostorybook/changelog
            gzip -9 -n /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package/usr/share/doc/ostorybook/changelog
            echo Copy application
            
            mkdir /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package/usr/share/ostorybook
            cp /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/oStorybook.jar /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package/usr/share/ostorybook/oStorybook.jar
            echo Modification for permissions
            find /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package/usr -type d -exec chmod 755 {} +
            chmod -R 755 /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package/DEBIAN/usr/bin
            echo set the md5
            cd /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package
            rm -f ./DEBIAN/md5sums
            find . -type f -not -path "./DEBIAN/*" -exec md5sum {} + | sort -k 2 | sed 's/\.\/\(.*\)/\1/' > ./DEBIAN/md5sums
            echo build of Debian package
            dpkg-deb --build /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/oStorybook-7.00.deb
            echo Cleaning...
            
            echo Build RPM package
            cd /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00
            alien -r /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/oStorybook-7.00.deb
            mv /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/ostorybook-7.00*.rpm oStorybook-7.00.rpm
            lintian -i -I /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/oStorybook-7.00.deb
            rm -r -f /xDev/oStorybook/oStorybook7/oStorybook7/distrib/7.00/debian-package
        